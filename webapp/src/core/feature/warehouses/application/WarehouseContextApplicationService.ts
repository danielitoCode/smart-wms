import type { Warehouse } from '../../domain/entity/Warehouse';
import type { ListWarehousesUseCase } from '../../domain/usecase/ListWarehousesUseCase';
import {
	assertWarehouseAuthorized,
	canSelectWarehouseContext,
	resolveActiveWarehouseId,
	resolveSelectableWarehouseIds,
	type WarehouseAuthority
} from '../../domain/context/WarehouseContext';

export type WarehouseContextSnapshot = {
	catalog: Warehouse[];
	selectableIds: number[];
	activeId: number | null;
	canSelect: boolean;
};

/**
 * Application orchestration for resolving the active warehouse context.
 * Domain remains the single source of authorization and selection rules.
 * The UI adapter owns persistence and reactive publication only.
 */
export class WarehouseContextApplicationService {
	private loadEpoch = 0;

	constructor(private readonly listWarehouses: Pick<ListWarehousesUseCase, 'execute'>) {}

	async load(input: {
		authority: WarehouseAuthority;
		savedId: number | null;
		previousId?: number | null;
	}): Promise<WarehouseContextSnapshot | null> {
		const epoch = ++this.loadEpoch;
		const catalog = await this.listWarehouses.execute();
		if (epoch !== this.loadEpoch) return null;
		return this.resolve({
			authority: input.authority,
			catalog,
			savedId: input.savedId,
			previousId: input.previousId
		});
	}

	cancelPendingLoads(): void {
		this.loadEpoch += 1;
	}

	canSelect(authority: WarehouseAuthority): boolean {
		return canSelectWarehouseContext(authority);
	}

	resolve(input: {
		authority: WarehouseAuthority;
		catalog: Warehouse[];
		savedId: number | null;
		previousId?: number | null;
	}): WarehouseContextSnapshot {
		const selectableIds = resolveSelectableWarehouseIds(
			input.authority,
			input.catalog.map((warehouse) => warehouse.id)
		);
		return {
			catalog: [...input.catalog],
			selectableIds,
			activeId: resolveActiveWarehouseId({
				authorizedIds: selectableIds,
				savedId: input.savedId,
				previousId: input.previousId
			}),
			canSelect: canSelectWarehouseContext(input.authority)
		};
	}

	assertCanSelect(input: {
		authority: WarehouseAuthority;
		warehouseId: number;
		selectableIds: readonly number[];
	}): void {
		if (!canSelectWarehouseContext(input.authority)) {
			throw new Error('Warehouse context selection is not permitted');
		}
		assertWarehouseAuthorized(input.authority, input.warehouseId, input.selectableIds);
		if (!input.selectableIds.includes(input.warehouseId)) {
			throw new Error('Warehouse is not in the active selectable catalog');
		}
	}

	assertActive(input: {
		authority: WarehouseAuthority;
		warehouseId: number | null;
		selectableIds: readonly number[];
	}): number {
		if (input.warehouseId == null) throw new Error('No active warehouse');
		assertWarehouseAuthorized(input.authority, input.warehouseId, input.selectableIds);
		if (!input.selectableIds.includes(input.warehouseId)) {
			throw new Error('Active warehouse is not in the authorized active catalog');
		}
		return input.warehouseId;
	}
}
