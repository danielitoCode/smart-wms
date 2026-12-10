import { describe, expect, it, vi } from 'vitest';
import type { ApiClient } from '../../../../../core/infrastructure/api/ApiClient';
import { PurchaseOrdersRemoteDataSource } from '../../../../../core/feature/purchase-orders/data/datasource/PurchaseOrdersRemoteDataSource';

describe('PurchaseOrdersRemoteDataSource', () => {
  it('serializes list filters through the shared ApiClient query contract', async () => {
    const get = vi.fn().mockResolvedValue({
      purchase_orders: [], total: 41, page: 2, per_page: 20, pages: 3
    });
    const source = new PurchaseOrdersRemoteDataSource({ get } as unknown as ApiClient);

    await source.list({
      warehouseId: 4, search: ' PO-12 ', status: 'PARTIAL',
      dateFrom: '2026-11-01', dateTo: '2026-11-30',
      page: 2, perPage: 20, includeArchived: true
    });

    expect(get).toHaveBeenCalledWith('/api/admin/purchase-orders', {
      query: {
        page: 2, per_page: 20, warehouse_id: 4, q: 'PO-12',
        status: 'PARTIAL', expected_from: '2026-11-01',
        expected_to: '2026-11-30', include_archived: 'true'
      }
    });
  });

  it('keeps pagination defaults and omits absent optional filters', async () => {
    const get = vi.fn().mockResolvedValue({ purchase_orders: [], total: 0, page: 1, per_page: 50, pages: 1 });
    const source = new PurchaseOrdersRemoteDataSource({ get } as unknown as ApiClient);
    await source.list();
    expect(get).toHaveBeenCalledWith('/api/admin/purchase-orders', {
      query: {
        page: 1, per_page: 50, warehouse_id: undefined, q: undefined,
        status: undefined, expected_from: undefined, expected_to: undefined,
        include_archived: undefined
      }
    });
  });
});

describe('PurchaseOrdersRemoteDataSource cancellation', () => {
  it('forwards the active warehouse request signal to list and mutation endpoints', async () => {
    const get = vi.fn().mockResolvedValue({ purchase_orders: [], total: 0, page: 1, per_page: 50, pages: 1 });
    const post = vi.fn().mockResolvedValue({});
    const source = new PurchaseOrdersRemoteDataSource({ get, post } as unknown as ApiClient);
    const controller = new AbortController();
    await source.list({ warehouseId: 4 }, controller.signal);
    await source.close(12, controller.signal);
    expect(get).toHaveBeenCalledWith('/api/admin/purchase-orders', expect.objectContaining({ signal: controller.signal }));
    expect(post).toHaveBeenCalledWith('/api/admin/purchase-orders/12/close', undefined, { signal: controller.signal });
  });
});
