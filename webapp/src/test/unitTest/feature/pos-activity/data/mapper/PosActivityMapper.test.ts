import { describe, expect, it } from 'vitest';
import { PosActivityMapper } from '../../../../../../core/feature/pos-activity/data/mapper/PosActivityMapper';

describe('PosActivityMapper', () => {
	it('maps POS rows with shared page metadata', () => {
		const page = PosActivityMapper.page({
			sales_orders: [{
				so_id: 12, so_number: 'SO-12', status: 'SHIPPED', order_type: 'sale',
				channel: 'counter', created_at: null, customer_name: null, customer_phone: null,
				external_txn_ref: null, warehouse_id: 4, total_cents: 1299,
				cashier_id: 'operator-1', terminal_id: 'POS-1', payment_method: 'cash'
			}],
			total: 51, page: 2, per_page: 25, pages: 3
		});

		expect(page).toMatchObject({ total: 51, page: 2, perPage: 25, pages: 3 });
		expect(page.salesOrders).toHaveLength(1);
		expect(page.salesOrders[0]).toMatchObject({
			salesOrderId: 12, salesOrderNumber: 'SO-12', totalCents: 1299
		});
	});
});
