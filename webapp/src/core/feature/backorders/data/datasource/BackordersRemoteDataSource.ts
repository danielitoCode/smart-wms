import type { ApiClient } from '#core/infrastructure/api/ApiClient.ts';
import type {
  BackorderAuditHistoryDto, BackorderDto, BackorderListDto, CancelBackorderResponseDto
} from '../dto/BackorderDto';
import type { BackorderQueueTab, CancelBackorderReason } from '../../domain/entity/Backorder';

export class BackordersRemoteDataSource {
  constructor(private readonly api: ApiClient) {}

  async list(warehouseId: number | null, tab: BackorderQueueTab): Promise<BackorderDto[]> {
    const response = await this.api.get<BackorderListDto>('/api/admin/backorders', {
      query: { tab, warehouse_id: warehouseId ?? undefined }
    });
    return response.backorders;
  }

  async auditHistory(id: number, page = 1): Promise<BackorderAuditHistoryDto> {
    return this.api.get<BackorderAuditHistoryDto>(
      '/api/admin/sales-orders/' + id + '/audit-history',
      { query: { page, per_page: 20 } }
    );
  }

  async cancel(id: number, reason: CancelBackorderReason): Promise<CancelBackorderResponseDto> {
    return this.api.post<CancelBackorderResponseDto>(
      '/api/admin/sales-orders/' + id + '/cancel-backorder',
      { cancellation_reason: reason }
    );
  }
}
