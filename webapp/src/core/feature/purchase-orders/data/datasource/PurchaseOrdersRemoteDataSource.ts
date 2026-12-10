import type { ApiClient } from '../../../../infrastructure/api/ApiClient';
import type {
  PurchaseOrderDetailDto, PurchaseOrderListDto, PurchaseOrderReceiptsDto
} from '../dto/PurchaseOrderDto';

export class PurchaseOrdersRemoteDataSource {
  constructor(private readonly api: ApiClient) {}

  async list(params: {
    warehouseId?: number | null; search?: string; status?: string; dateFrom?: string;
    dateTo?: string; page?: number; perPage?: number; includeArchived?: boolean;
  } = {}, signal?: AbortSignal): Promise<PurchaseOrderListDto> {
    return this.api.get<PurchaseOrderListDto>('/api/admin/purchase-orders', {
      ...(signal ? { signal } : {}),
      query: {
        page: params.page ?? 1,
        per_page: params.perPage ?? 50,
        warehouse_id: params.warehouseId ?? undefined,
        q: params.search?.trim() || undefined,
        status: params.status || undefined,
        expected_from: params.dateFrom || undefined,
        expected_to: params.dateTo || undefined,
        include_archived: params.includeArchived ? 'true' : undefined
      }
    });
  }

  detail(id: number, signal?: AbortSignal): Promise<PurchaseOrderDetailDto> {
    return this.api.get<PurchaseOrderDetailDto>(`/api/admin/purchase-orders/${id}`, signal ? { signal } : undefined);
  }

  create(body: Record<string, unknown>, signal?: AbortSignal): Promise<PurchaseOrderDetailDto> {
    return this.api.post<PurchaseOrderDetailDto>('/api/admin/purchase-orders', body, signal ? { signal } : undefined);
  }

  async update(id: number, body: Record<string, unknown>, signal?: AbortSignal): Promise<void> {
    await this.api.put(`/api/admin/purchase-orders/${id}`, body, signal ? { signal } : undefined);
  }

  async addLine(id: number, body: Record<string, unknown>, signal?: AbortSignal): Promise<void> {
    await this.api.post(`/api/admin/purchase-orders/${id}/lines`, body, signal ? { signal } : undefined);
  }

  async updateLine(id: number, lineId: number, quantityOrdered: number, signal?: AbortSignal): Promise<void> {
    await this.api.request(`/api/admin/purchase-orders/${id}/lines/${lineId}`, {
      method: 'PATCH', body: { quantity_ordered: quantityOrdered }, ...(signal ? { signal } : {})
    });
  }

  async deleteLine(id: number, lineId: number, signal?: AbortSignal): Promise<void> {
    await this.api.delete(`/api/admin/purchase-orders/${id}/lines/${lineId}`, signal ? { signal } : undefined);
  }

  async listReceipts(id: number, signal?: AbortSignal): Promise<PurchaseOrderReceiptsDto> {
    return this.api.get<PurchaseOrderReceiptsDto>(`/api/admin/purchase-orders/${id}/receipts`, signal ? { signal } : undefined);
  }

  async close(id: number, signal?: AbortSignal): Promise<void> {
    await this.api.post(`/api/admin/purchase-orders/${id}/close`, undefined, signal ? { signal } : undefined);
  }

  async reopen(id: number, signal?: AbortSignal): Promise<void> {
    await this.api.post(`/api/admin/purchase-orders/${id}/reopen`, undefined, signal ? { signal } : undefined);
  }
}
