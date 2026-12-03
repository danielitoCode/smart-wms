import { beforeEach, describe, expect, it, vi } from 'vitest';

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

vi.mock('../../../../../core/feature/purchase-orders/di/purchaseOrders.dependencies', () => ({
  createPurchaseOrdersDependencies: () => deps
}));

import { createPurchaseOrdersState } from '../../../../../core/feature/purchase-orders/ui/state/purchaseOrdersState.svelte';

function deferred<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((done) => { resolve = done; });
  return { promise, resolve };
}

function order(id: number) {
  return { id, purchaseOrderId: id, orderNumber: `PO-${id}` } as never;
}

describe('purchaseOrdersState request ownership', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    deps.list.execute.mockResolvedValue({ items: [], total: 0, page: 1, perPage: 50, pages: 1 });
    deps.detail.execute.mockImplementation(async (id: number) => order(id));
    deps.receipts.execute.mockResolvedValue([]);
  });

  it('does not let an older detail or receipt request replace the newest selection', async () => {
    const firstReceipts = deferred<Array<{ id: number }>>();
    deps.detail.execute.mockResolvedValueOnce(order(1)).mockResolvedValueOnce(order(2));
    deps.receipts.execute.mockReturnValueOnce(firstReceipts.promise).mockResolvedValueOnce([{ id: 2 }]);

    const state = createPurchaseOrdersState();
    const first = state.detail(1);
    await Promise.resolve();
    const second = state.detail(2);
    await second;
    firstReceipts.resolve([{ id: 1 }]);
    await first;

    expect(state.selected).toMatchObject({ id: 2 });
    expect(state.receipts).toEqual([{ id: 2 }]);
    expect(state.loading).toBe(false);
  });

  it('clears and invalidates detail when the warehouse context changes', async () => {
    const pendingDetail = deferred<never>();
    deps.detail.execute.mockReturnValueOnce(pendingDetail.promise);
    const state = createPurchaseOrdersState();
    const pending = state.detail(7);

    await state.load(4);
    pendingDetail.resolve(order(7));
    await pending;

    expect(state.selected).toBeNull();
    expect(state.receipts).toEqual([]);
  });

  it('does not allow an older receipt request to publish after selection is cleared', async () => {
    const pendingReceipts = deferred<Array<{ id: number }>>();
    deps.receipts.execute.mockReturnValueOnce(pendingReceipts.promise);
    const state = createPurchaseOrdersState();
    const pending = state.detail(3);
    await Promise.resolve();
    state.clearSelected();
    pendingReceipts.resolve([{ id: 3 }]);
    await pending;

    expect(state.selected).toBeNull();
    expect(state.receipts).toEqual([]);
  });
});
