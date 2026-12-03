import type { ApiClient } from '../../../../infrastructure/api/ApiClient';
import type { PosActivityDto, PosActivityListDto, PosActivitySummaryDto } from '../dto/PosActivityDto';
import type { PosActivityQuery } from '../../domain/entity/PosActivity';
export class PosActivityRemoteDataSource {
	constructor(private api:ApiClient){}
	async list(q: PosActivityQuery = {}) {
		return this.api.get<PosActivityListDto>('/api/admin/pos/sales-orders', {
			query: {
				page: q.page ?? 1,
				per_page: Math.min(q.perPage ?? 50, 200),
				order_type: q.orderType ?? 'sale',
				date: q.date,
				terminal_id: q.terminalId,
				cashier_id: q.cashierId,
				status: q.status,
				channel: q.channel
			}
		});
	}
	summary(date:string){return this.api.get<PosActivitySummaryDto>('/api/admin/pos/summary?date='+encodeURIComponent(date));}
}
