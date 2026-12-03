import type { ApiClient } from '../../../../infrastructure/api/ApiClient';
import type { CycleCountSubmitLine } from '../../domain/entity/CycleCount';
import type {
	CreateCycleCountResponseDto,
	CycleCountDetailDto,
	CycleCountSubmitLineDto,
	CycleCountSubmitResponseDto,
	InventoryOverviewDto,
	ItemBarcodeLookupDto
} from '../dto/InventoryDto';

export type InventoryRequestParams = {
	warehouseId?: number;
	itemId?: number;
	binId?: number;
	query?: string;
	page?: number;
	perPage?: number;
};

export class InventoryRemoteDataSource {
	constructor(private readonly api: ApiClient) {}

	async getOverview(params: InventoryRequestParams = {}): Promise<InventoryOverviewDto> {
		return this.api.get<InventoryOverviewDto>('/api/admin/inventory', {
			query: {
				warehouse_id: params.warehouseId,
				item_id: params.itemId,
				bin_id: params.binId,
				q: params.query?.trim() || undefined,
				page: params.page ?? 1,
				per_page: params.perPage ?? 50
			}
		});
	}

	lookupBarcode(barcode: string): Promise<ItemBarcodeLookupDto> {
		return this.api.get<ItemBarcodeLookupDto>('/api/lookup/item/' + encodeURIComponent(barcode));
	}

	async createCycleCounts(warehouseId: number, binIds: number[]): Promise<CreateCycleCountResponseDto> {
		return this.api.post<CreateCycleCountResponseDto>('/api/inventory/cycle-count/create', {
			warehouse_id: warehouseId,
			bin_ids: binIds
		});
	}

	async getCycleCount(countId: number): Promise<CycleCountDetailDto> {
		return this.api.get<CycleCountDetailDto>(`/api/inventory/cycle-count/${countId}`);
	}

	async submitCycleCount(
		countId: number,
		lines: CycleCountSubmitLine[]
	): Promise<CycleCountSubmitResponseDto> {
		const payloadLines: CycleCountSubmitLineDto[] = lines.map((line) => {
			if ('countLineId' in line) {
				return {
					count_line_id: line.countLineId,
					counted_quantity: line.countedQuantity
				};
			}
			return {
				unexpected: true,
				item_id: line.itemId,
				...(line.sku != null ? { sku: line.sku } : {}),
				counted_quantity: line.countedQuantity
			};
		});

		return this.api.post<CycleCountSubmitResponseDto>('/api/inventory/cycle-count/submit', {
			count_id: countId,
			lines: payloadLines
		});
	}
}
