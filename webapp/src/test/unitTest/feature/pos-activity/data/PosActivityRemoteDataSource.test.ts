import { describe, expect, it, vi } from 'vitest';
import type { ApiClient } from '../../../../../core/infrastructure/api/ApiClient';
import { PosActivityRemoteDataSource } from '../../../../../core/feature/pos-activity/data/datasource/PosActivityRemoteDataSource';

describe('PosActivityRemoteDataSource', () => {
	it('preserves POS filters and caps the requested page size at the endpoint limit', async () => {
		const api = { get: vi.fn().mockResolvedValue({ sales_orders: [], total: 0, page: 2, per_page: 200, pages: 1 }) } as unknown as ApiClient;
		await new PosActivityRemoteDataSource(api).list({
			page: 2, perPage: 500, orderType: 'refund', date: '2026-12-02',
			terminalId: 'POS-1', cashierId: 'cashier-1', status: 'REFUNDED', channel: 'counter'
		});
		expect(api.get).toHaveBeenCalledWith('/api/admin/pos/sales-orders', {
			query: {
				page: 2, per_page: 200, order_type: 'refund', date: '2026-12-02',
				terminal_id: 'POS-1', cashier_id: 'cashier-1', status: 'REFUNDED', channel: 'counter'
			}
		});
	});

	it('uses the endpoint default order type and pagination', async () => {
		const api = { get: vi.fn().mockResolvedValue({ sales_orders: [], total: 0, page: 1, per_page: 50, pages: 1 }) } as unknown as ApiClient;
		await new PosActivityRemoteDataSource(api).list();
		expect(api.get).toHaveBeenCalledWith('/api/admin/pos/sales-orders', {
			query: {
				page: 1, per_page: 50, order_type: 'sale', date: undefined,
				terminal_id: undefined, cashier_id: undefined, status: undefined, channel: undefined
			}
		});
	});
});
