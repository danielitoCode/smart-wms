import { describe, expect, it, vi } from 'vitest';
import type { ApiClient } from '../../../../../core/infrastructure/api/ApiClient';
import { AuditLogRemoteDataSource } from '../../../../../core/feature/audit-log/data/datasource/AuditLogRemoteDataSource';

describe('AuditLogRemoteDataSource', () => {
	it('normalizes and serializes supported audit filters through ApiClient', async () => {
		const api = { get: vi.fn().mockResolvedValue({ entries: [], total: 0, page: 1, per_page: 25, pages: 1 }) } as unknown as ApiClient;
		await new AuditLogRemoteDataSource(api).list({
			page: 1, perPage: 25, sortBy: 'action_type', sortDirection: 'asc',
			actionType: ' PICK ', actor: ' operator ', startDate: '2026-12-01',
			endDate: '2026-12-02', itemId: 0
		});
		expect(api.get).toHaveBeenCalledWith('/api/admin/audit-log', {
			query: {
				page: 1, per_page: 25, sort_by: 'action_type', sort_direction: 'asc',
				action_type: 'PICK', user_id: 'operator', start_date: '2026-12-01',
				end_date: '2026-12-02T23:59:59.999999', item_id: 0
			}
		});
	});
});
