import { describe, expect, it, vi } from 'vitest';
import { createWebhooksState } from '../../../../../core/feature/webhooks/ui/state/webhooksState.svelte';

function deferred<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((done) => { resolve = done; });
  return { promise, resolve };
}

const subscription = (id: string) => ({
  subscriptionId: id,
  connectorId: 'erp',
  displayName: id,
  deliveryUrl: 'https://example.com',
  subscriptionFilter: {},
  status: 'active',
  pauseReason: null,
  rateLimitPerSecond: 10,
  pendingCeiling: 20,
  dlqCeiling: 5,
  lastDeliveredEventId: null,
  createdAt: null,
  updatedAt: null,
  stats: {
    attempts24h: 0, succeeded24h: 0, failed24h: 0, dlq24h: 0,
    successRate24h: null, pendingCount: 0
  }
}) as never;

function dependencies() {
  return {
    list: { execute: vi.fn().mockResolvedValue([]) },
    listConnectors: { execute: vi.fn().mockResolvedValue([]) },
    detail: { execute: vi.fn().mockImplementation(async (id: string) => subscription(id)) },
    create: { execute: vi.fn() },
    update: { execute: vi.fn() },
    remove: { execute: vi.fn() },
    rotateSecret: { execute: vi.fn() },
    getDlq: { execute: vi.fn().mockResolvedValue({ deliveries: [], total: 0 }) },
    getStats: { execute: vi.fn().mockResolvedValue({ window: '24h' }) },
    getErrors: { execute: vi.fn().mockResolvedValue({ deliveries: [], errorKinds: [], total: 0 }) },
    replayEvent: { execute: vi.fn().mockResolvedValue({}) },
    replayBatch: { execute: vi.fn().mockResolvedValue({ replayedCount: 0 }) }
  };
}

describe('webhooks state request ownership', () => {
  it('keeps the latest selected subscription when detail responses arrive out of order', async () => {
    const deps = dependencies();
    const oldDetail = deferred<never>();
    deps.detail.execute.mockReturnValueOnce(oldDetail.promise).mockResolvedValueOnce(subscription('new'));
    const state = createWebhooksState(deps as never);

    const oldRequest = state.detail('old');
    await state.detail('new');
    oldDetail.resolve(subscription('old'));
    await oldRequest;

    expect(state.selected?.subscriptionId).toBe('new');
  });

  it('discards DLQ data that finishes after the selected subscription changes', async () => {
    const deps = dependencies();
    const oldDlq = deferred<{ deliveries: Array<{ deliveryId: number }>; total: number }>();
    deps.getDlq.execute.mockReturnValueOnce(oldDlq.promise);
    const state = createWebhooksState(deps as never);
    await state.detail('old');

    const pending = state.loadDlq('old');
    await state.detail('new');
    oldDlq.resolve({ deliveries: [{ deliveryId: 99 }], total: 1 });
    await pending;

    expect(state.selected?.subscriptionId).toBe('new');
    expect(state.dlq).toEqual([]);
    expect(state.dlqTotal).toBe(0);
  });

  it('clears all selected-subscription panels when selection is explicitly cleared', async () => {
    const deps = dependencies();
    const state = createWebhooksState(deps as never);
    await state.detail('one');
    await state.loadDlq('one');
    await state.loadStats('one');
    await state.loadErrors({ subscriptionId: 'one' } as never);

    state.clearSelected();

    expect(state.selected).toBeNull();
    expect(state.dlq).toEqual([]);
    expect(state.stats).toBeNull();
    expect(state.errors).toEqual([]);
  });
});
