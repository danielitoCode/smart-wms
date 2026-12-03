import { describe, expect, it, vi } from 'vitest';
import type { ApiClient } from '../../../../../core/infrastructure/api/ApiClient';
import { InventoryRemoteDataSource } from '../../../../../core/feature/inventory/data/datasource/InventoryRemoteDataSource';

describe('InventoryRemoteDataSource', () => {
	it('serializes inventory filters through the shared ApiClient query contract', async () => {
		const api = { get: vi.fn().mockResolvedValue({ inventory: [], total: 0, page: 2, per_page: 25, pages: 1 }) } as unknown as ApiClient;
		const source = new InventoryRemoteDataSource(api);
		await source.getOverview({ warehouseId: 4, itemId: 0, binId: 7, query: '  SKU-7  ', page: 2, perPage: 25 });
		expect(api.get).toHaveBeenCalledWith('/api/admin/inventory', {
			query: { warehouse_id: 4, item_id: 0, bin_id: 7, q: 'SKU-7', page: 2, per_page: 25 }
		});
	});

	it('applies the documented default page and page size', async () => {
		const api = { get: vi.fn().mockResolvedValue({ inventory: [], total: 0, page: 1, per_page: 50, pages: 1 }) } as unknown as ApiClient;
		await new InventoryRemoteDataSource(api).getOverview();
		expect(api.get).toHaveBeenCalledWith('/api/admin/inventory', {
			query: { warehouse_id: undefined, item_id: undefined, bin_id: undefined, q: undefined, page: 1, per_page: 50 }
		});
	});
});
