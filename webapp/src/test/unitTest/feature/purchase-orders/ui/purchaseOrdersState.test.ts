import { beforeEach, describe, expect, it, vi } from 'vitest';

const warehouse = vi.hoisted(() => ({ id: 1 as number | null, generation: 0, controllers: [] as AbortController[] }));
const deps = vi.hoisted(() => ({
  list: { execute: vi.fn() },
  detail: { execute: vi.fn() },
  receipts: { execute: vi.fn() },
  create: { execute: vi.fn() },
  update: { execute: vi.fn() },
  addLine: { execute: vi.fn() },
  updateLine: { execute: vi.fn() },
  deleteLine: { execute: vi.fn() },
  close: { execute: vi.fn() },
  reopen: { execute: vi.fn() }
}));

vi.mock('svelte', () => ({
  getContext: () => ({
    get warehouseId() { return warehouse.id; },
    requireWarehouseId: () => {
      if (warehouse.id == null) throw new Error('No active warehouse');
      return warehouse.id;
    },
    beginScopedRequest: () => {
      const controller = new AbortController();
      const generation = warehouse.generation;
      warehouse.controllers.push(controller);
      return {
        signal: controller.signal,
        generation,
        isCurrent: () => generation === warehouse.generation,
        release: () => undefined
      };
    }
  })
}));

vi.mock('../../../../../core/feature/purchase-orders/di/purchaseOrders.dependencies', () => ({
  createPurchaseOrdersDependencies: () => deps
}));

import { createPurchaseOrdersState } from '../../../../../core/feature/purchase-orders/ui/state/purchaseOrdersState.svelte';

function deferred<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((done) => { resolve = done; });
  return { promise, resolve };
}

function order(id: number, warehouseId = 1) {
  return { poId: id, warehouseId, poNumber: `PO-${id}`, lines: [] } as never;
}
function switchWarehouse(id: number | null) {
  warehouse.id = id;
  warehouse.generation += 1;
  for (const controller of warehouse.controllers) controller.abort();
  warehouse.controllers = [];
}

describe('purchaseOrdersState warehouse ownership', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    switchWarehouse(1);
    deps.list.execute.mockResolvedValue({ items: [], total: 0, page: 1, perPage: 50, pages: 1 });
    deps.detail.execute.mockImplementation(async (id: number) => order(id));
    deps.receipts.execute.mockResolvedValue([]);
  });

  it('does not let an older detail or receipt request replace the newest selection', async () => {
    const firstReceipts = deferred<Array<{ receiptId: number; warehouseId: number }>>();
    deps.detail.execute.mockResolvedValueOnce(order(1)).mockResolvedValueOnce(order(2));
    deps.receipts.execute.mockReturnValueOnce(firstReceipts.promise).mockResolvedValueOnce([]);
    const state = createPurchaseOrdersState();
    const first = state.detail(1);
    await Promise.resolve();
    const second = state.detail(2);
    await second;
    firstReceipts.resolve([{ receiptId: 1, warehouseId: 1 }]);
    await first;
    expect(state.selected).toMatchObject({ poId: 2 });
    expect(state.receipts).toEqual([]);
    expect(state.loading).toBe(false);
  });

  it('aborts and discards detail work after the active warehouse changes', async () => {
    const pendingDetail = deferred<never>();
    deps.detail.execute.mockReturnValueOnce(pendingDetail.promise);
    const state = createPurchaseOrdersState();
    const pending = state.detail(7);
    switchWarehouse(4);
    await state.load(4);
    pendingDetail.resolve(order(7, 1));
    await pending;
    expect(state.selected).toBeNull();
    expect(state.receipts).toEqual([]);
    expect(deps.detail.execute.mock.calls[0][1]).toBeInstanceOf(AbortSignal);
    expect((deps.detail.execute.mock.calls[0][1] as AbortSignal).aborted).toBe(true);
  });

  it('rejects an order whose warehouse differs from the active warehouse', async () => {
    deps.detail.execute.mockResolvedValueOnce(order(9, 4));
    const state = createPurchaseOrdersState();
    expect(await state.detail(9)).toBe(false);
    expect(state.selected).toBeNull();
    expect(state.error).toMatch(/otro almacén|almacén activo/i);
  });

  it('keeps the order visible but rejects receipt history from another warehouse', async () => {
    deps.receipts.execute.mockResolvedValueOnce([{ receiptId: 4, warehouseId: 2 }]);
    const state = createPurchaseOrdersState();
    expect(await state.detail(4)).toBe(true);
    expect(state.selected).toMatchObject({ poId: 4, warehouseId: 1 });
    expect(state.receipts).toEqual([]);
    expect(state.receiptsError).toMatch(/otro almacén/i);
  });

  it('blocks mutations when the selected order is not owned by the active warehouse', async () => {
    const state = createPurchaseOrdersState();
    await state.detail(10);
    switchWarehouse(2);
    expect(await state.update(10, { notes: 'blocked' })).toBe(false);
    expect(deps.update.execute).not.toHaveBeenCalled();
  });

  it('rejects list responses containing orders from another warehouse', async () => {
    deps.list.execute.mockResolvedValueOnce({
      items: [order(4, 2)], total: 1, page: 1, perPage: 50, pages: 1
    });
    const state = createPurchaseOrdersState();
    expect(await state.load(1)).toBe(false);
    expect(state.rows).toEqual([]);
    expect(state.error).toMatch(/otro almacén/i);
  });

  it('does not allow an older receipt request to publish after selection is cleared', async () => {
    const pendingReceipts = deferred<Array<{ receiptId: number; warehouseId: number }>>();
    deps.receipts.execute.mockReturnValueOnce(pendingReceipts.promise);
    const state = createPurchaseOrdersState();
    const pending = state.detail(3);
    await Promise.resolve();
    state.clearSelected();
    pendingReceipts.resolve([{ receiptId: 3, warehouseId: 1 }]);
    await pending;
    expect(state.selected).toBeNull();
    expect(state.receipts).toEqual([]);
  });
});
