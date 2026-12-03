import { describe, expect, it, vi } from 'vitest';
import type { ApiClient } from '../../../../../core/infrastructure/api/ApiClient';
import { ItemRemoteDataSource } from '../../../../../core/feature/items/data/datasource/ItemRemoteDataSource';

describe('ItemRemoteDataSource', () => {
	it('preserves the raw array contract of item lookup search', async () => {
		const rows = [{ item_id: 3, sku: 'SKU-3', item_name: 'Widget' }];
		const api = { get: vi.fn().mockResolvedValue(rows) } as unknown as ApiClient;
		await expect(new ItemRemoteDataSource(api).search('SKU-3')).resolves.toEqual(rows);
		expect(api.get).toHaveBeenCalledWith('/api/lookup/item/search', { query: { q: 'SKU-3' } });
	});
});
