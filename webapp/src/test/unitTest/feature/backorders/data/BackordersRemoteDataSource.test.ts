import { describe, expect, it, vi } from 'vitest';
import type { ApiClient } from '../../../../../core/infrastructure/api/ApiClient';
import { BackordersRemoteDataSource } from '../../../../../core/feature/backorders/data/datasource/BackordersRemoteDataSource';

function createApi() {
  return {
    get: vi.fn().mockImplementation((path: string) => path.includes('audit-history')
      ? Promise.resolve({ entries: [], total: 0, page: 1, per_page: 20, pages: 1 })
      : Promise.resolve({ backorders: [] })),
    post: vi.fn().mockResolvedValue({
      message: 'Backorder cancelled', bo_so_id: 41, cancellation_reason: 'refunded', audit_log_id: 8
    })
  } as unknown as ApiClient;
}

describe('BackordersRemoteDataSource', () => {
  it('requests the waiting queue scoped to the selected warehouse', async () => {
    const api = createApi();
    await new BackordersRemoteDataSource(api).list(3, 'waiting');
    expect(api.get).toHaveBeenCalledWith('/api/admin/backorders', { query: { tab: 'waiting', warehouse_id: 3 } });
  });

  it('does not invent a warehouse filter when the caller explicitly requests an unscoped queue', async () => {
    const api = createApi();
    await new BackordersRemoteDataSource(api).list(null, 'ready-to-ship');
    expect(api.get).toHaveBeenCalledWith('/api/admin/backorders', { query: { tab: 'ready-to-ship', warehouse_id: undefined } });
  });

  it('requests paginated audit history through the warehouse-scoped sales-order endpoint', async () => {
    const api = createApi();
    await new BackordersRemoteDataSource(api).auditHistory(41, 2);
    expect(api.get).toHaveBeenCalledWith('/api/admin/sales-orders/41/audit-history', { query: { page: 2, per_page: 20 } });
  });

  it('posts the backend cancellation reason to the dedicated backorder route', async () => {
    const api = createApi();
    const response = await new BackordersRemoteDataSource(api).cancel(41, 'refunded');
    expect(api.post).toHaveBeenCalledWith(
      '/api/admin/sales-orders/41/cancel-backorder',
      { cancellation_reason: 'refunded' }
    );
    expect(response.bo_so_id).toBe(41);
    expect(response.cancellation_reason).toBe('refunded');
  });
});
