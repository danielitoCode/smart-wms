import type { ApiClient } from '#core/infrastructure/api/ApiClient';
import type { AuditLogQuery } from '../../domain/entity/AuditLogEntry';
import type { AuditLogListResponseDto } from '../dto/AuditLogDto';

export class AuditLogRemoteDataSource {
	constructor(private readonly api: ApiClient) {}

	list(query: AuditLogQuery = {}): Promise<AuditLogListResponseDto> {
		const endDate = query.endDate && /^\d{4}-\d{2}-\d{2}$/.test(query.endDate)
			? query.endDate + 'T23:59:59.999999'
			: query.endDate;
		return this.api.get<AuditLogListResponseDto>('/api/admin/audit-log', {
			query: {
				page: query.page ?? 1,
				per_page: query.perPage ?? 50,
				sort_by: query.sortBy ?? 'created_at',
				sort_direction: query.sortDirection ?? 'desc',
				action_type: query.actionType?.trim() || undefined,
				user_id: query.actor?.trim() || undefined,
				start_date: query.startDate,
				end_date: endDate,
				item_id: query.itemId
			}
		});
	}
}
