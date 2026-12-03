import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { PendingPutawayItem, ConfirmPutawayResult } from '../../../../../core/feature/putaway/domain/entity/Putaway';
import type { PutawayDependencies } from '../../../../../core/feature/putaway/di/putaway.dependencies';
import { createPutawayState } from '../../../../../core/feature/putaway/ui/state/putawayState.svelte';

const pendingItem: PendingPutawayItem = {
	inventoryId: 17,
	itemId: 4,
	sku: 'SKU-004',
	itemName: 'Test item',
	quantity: 8,
	binId: 2,
	binCode: 'STAGE-02',
	binBarcode: null,
	lotNumber: null,
	suggestedBin: {
		binId: 9,
		binCode: 'PICK-04',
		binBarcode: 'PICK-04-BC',
		zoneName: 'Pick Zone',
		priority: 1
	}
};

const confirmed: ConfirmPutawayResult = {
	message: 'Put-away confirmed',
	transferId: 91,
	item: 'SKU-004',
	fromBin: 'STAGE-02',
	toBin: 'PICK-04',
	quantity: 8
};

function createSelection(warehouseId: number | null = 7) {
	return {
		get warehouseId() { return warehouseId; },
		get initialized() { return true; },
		get generation() { return 1; },
		requireWarehouseId: () => { if (warehouseId == null) throw new Error('No active warehouse'); return warehouseId; }
	} as unknown as import('../../../../../core/feature/warehouses/ui/state/warehouseSelectionState.svelte').WarehouseSelectionState;
}

function createDependencies() {
	return {
		listPending: { execute: vi.fn().mockResolvedValue([pendingItem]) },
		stagingSummary: { execute: vi.fn().mockResolvedValue([]) },
		suggestDestination: { execute: vi.fn().mockResolvedValue({ itemId: 4, sku: 'SKU-004', itemName: 'Test item', preferredBin: pendingItem.suggestedBin, suggestedBin: pendingItem.suggestedBin }) },
		updatePreferredBin: { execute: vi.fn().mockResolvedValue({ message: 'Preferred bin saved', itemId: 4, binId: 9, binCode: 'PICK-04' }) },
		confirm: { execute: vi.fn().mockResolvedValue(confirmed) }
	} as unknown as PutawayDependencies;
}

describe('Putaway UI state', () => {
	let dependencies: PutawayDependencies;

	beforeEach(() => {
		dependencies = createDependencies();
	});

	it('preselects the suggested bin ID and keeps its code and priority in domain state', async () => {
		const state = createPutawayState(dependencies, createSelection());
		await state.load();

		expect(state.items[0].suggestedBin).toEqual(pendingItem.suggestedBin);
		expect(state.toBinByKey[state.keyOf(pendingItem)]).toBe('9');
	});

	it('confirms using the preselected suggestion without operator-entered IDs', async () => {
		const state = createPutawayState(dependencies, createSelection());
		await state.load();

		await expect(state.confirm(pendingItem)).resolves.toBe(true);

		expect(dependencies.confirm.execute).toHaveBeenCalledWith({
			itemId: 4,
			fromBinId: 2,
			toBinId: 9,
			quantity: 8,
			lotNumber: null
		});
		expect(dependencies.listPending.execute).toHaveBeenCalledTimes(2);
	});

	it('confirms with a scanned destination barcode and source bin barcode', async () => {
		const scannedItem = { ...pendingItem, binBarcode: 'STAGE-02-BC' };
		vi.mocked(dependencies.listPending.execute).mockResolvedValue([scannedItem]);
		const state = createPutawayState(dependencies, createSelection());
		await state.load();
		state.setToBarcode(scannedItem, 'PICK-04-BC');
		await expect(state.confirm(scannedItem)).resolves.toBe(true);
		expect(dependencies.confirm.execute).toHaveBeenCalledWith({
			itemId: 4, fromBinBarcode: 'STAGE-02-BC', toBinBarcode: 'PICK-04-BC',
			quantity: 8, lotNumber: null
		});
	});

	it('refreshes staging summary after successful putaway', async () => {
		const state = createPutawayState(dependencies, createSelection());
		await state.load();
		await state.confirm(pendingItem);
		expect(dependencies.stagingSummary.execute).toHaveBeenCalledTimes(2);
	});

	it('does not preselect a destination when no preferred or default bin exists', async () => {
		const withoutSuggestion = { ...pendingItem, suggestedBin: null };
		vi.mocked(dependencies.listPending.execute).mockResolvedValueOnce([withoutSuggestion]);
		const state = createPutawayState(dependencies, createSelection());
		await state.load();

		expect(state.toBinByKey[state.keyOf(withoutSuggestion)]).toBeUndefined();
	});
	it('clears pending work and form selections when warehouse context changes', async () => {
		const state = createPutawayState(dependencies, createSelection());
		await state.load();
		expect(state.items).toHaveLength(1);
		state.resetForWarehouseChange();
		expect(state.items).toEqual([]);
		expect(state.stagingBins).toEqual([]);
		expect(state.toBinByKey).toEqual({});
		expect(state.loadedOnce).toBe(false);
	});

	it('rejects actions from a stale list after the global warehouse changes', async () => {
		const active = { id: 7 };
		const context = {
			get warehouseId() { return active.id; },
			get initialized() { return true; },
			get generation() { return 1; },
			requireWarehouseId: () => active.id
		} as unknown as import('../../../../../core/feature/warehouses/ui/state/warehouseSelectionState.svelte').WarehouseSelectionState;
		const state = createPutawayState(dependencies, context);
		await state.load();
		active.id = 8;
		await expect(state.confirm(pendingItem)).resolves.toBe(false);
		expect(dependencies.confirm.execute).not.toHaveBeenCalled();
	});

});
