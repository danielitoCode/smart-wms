import { beforeEach, describe, expect, it, vi } from 'vitest';

const mocks = vi.hoisted(() => ({
	getInventoryOverview: { execute: vi.fn() },
	getItemInventory: { execute: vi.fn() },
	lookupBarcode: { execute: vi.fn() },
	listBins: { execute: vi.fn() },
	lookupOperationalBin: { execute: vi.fn() }
}));
const selection = {
	warehouseId: 1 as number | null,
	generation: 0,
	warehouses: [
		{ id: 1, code: 'WH-1', name: 'Warehouse 1' },
		{ id: 2, code: 'WH-2', name: 'Warehouse 2' }
	],
	selectableIds: [1, 2],
	requireWarehouseId: () => {
		if (selection.warehouseId == null) throw new Error('No active warehouse');
		return selection.warehouseId;
	}
};

vi.mock('svelte', () => ({ getContext: () => selection }));
vi.mock('../../../../../core/feature/inventory/di/inventory.dependencies', () => ({
	createInventoryDependencies: () => mocks
}));
vi.mock('../../../../../core/feature/warehouses/di/warehouses.dependencies', () => ({
	createWarehousesDependencies: () => mocks
}));

import { createInventoryOverviewState } from '../../../../../core/feature/inventory/ui/state/inventoryState.svelte';
import { notifyWarehouseChanged, resetWarehouseRequestScopeForTests } from '../../../../../core/infrastructure/warehouse/WarehouseRequestScope';

const page = (items: Array<Record<string, unknown>> = []) => ({
	items, page: 1, perPage: 50, total: items.length, pages: 1
});

const deferred = <T,>() => {
	let resolve!: (value: T) => void;
	let reject!: (reason?: unknown) => void;
	const promise = new Promise<T>((res, rej) => { resolve = res; reject = rej; });
	return { promise, resolve, reject };
};

describe('inventory lookup state', () => {
	beforeEach(() => {
		vi.clearAllMocks();
		resetWarehouseRequestScopeForTests();
		selection.warehouseId = 1;
		selection.generation = 0;
		mocks.listBins.execute.mockResolvedValue({ items: [] });
		mocks.getInventoryOverview.execute.mockResolvedValue(page());
		mocks.getItemInventory.execute.mockResolvedValue(page());
	});

	it('uses the shared operational catalog instead of the administrative catalog', async () => {
		const state = createInventoryOverviewState();
		await expect(state.initialize()).resolves.toBe(true);
		expect(state.warehouses.map((warehouse) => warehouse.id)).toEqual([1, 2]);
		expect(mocks.getInventoryOverview.execute).toHaveBeenCalledWith({
			warehouseId: 1,
			binId: undefined,
			itemId: undefined,
			query: '',
			page: 1,
			perPage: 50
		});
	});

	it('fails closed when the shared warehouse context has no active warehouse', async () => {
		selection.warehouseId = null;
		const state = createInventoryOverviewState();
		await expect(state.initialize()).resolves.toBe(false);
		expect(state.warehouseId).toBeUndefined();
		expect(state.items).toEqual([]);
		expect(mocks.getInventoryOverview.execute).not.toHaveBeenCalled();
	});

	it('rejects a local warehouse override that differs from the shared context', async () => {
		const state = createInventoryOverviewState();
		await state.initialize();
		const callsBefore = mocks.getInventoryOverview.execute.mock.calls.length;
		await expect(state.load({ warehouseId: 2 })).resolves.toBe(false);
		expect(mocks.getInventoryOverview.execute).toHaveBeenCalledTimes(callsBefore);
		expect(state.warehouseId).toBe(1);
	});

	it('loads item barcode stock only for the selected warehouse', async () => {
		mocks.lookupBarcode.execute.mockResolvedValue({ itemId: 12, sku: 'SKU-12', itemName: 'Bearing', upc: '0012' });
		const state = createInventoryOverviewState();
		await state.initialize();
		await expect(state.lookupBarcode('0012')).resolves.toBe(true);
		expect(mocks.getItemInventory.execute).toHaveBeenCalledWith(12, { warehouseId: 1, page: 1, perPage: 50 });
		expect(state.itemBarcodeResult?.itemId).toBe(12);
	});

	it('loads bin contents and rejects a bin outside the selected warehouse', async () => {
		mocks.lookupOperationalBin.execute.mockResolvedValue({
			bin: { id: 7, warehouseId: 2, code: 'B-02', barcode: 'B02', binType: 'Pickable', zoneName: null, aisle: null, rowNumber: null, levelNumber: null },
			items: []
		});
		const state = createInventoryOverviewState();
		await state.initialize();
		await expect(state.lookupBinContents('B02')).resolves.toBe(false);
		expect(state.lookupError).toMatch(/no pertenece al almacén seleccionado/i);
		expect(state.binContentsResult).toBeNull();
		expect(mocks.getInventoryOverview.execute).toHaveBeenCalledTimes(1);
	});

	it('surfaces lookup API errors without replacing the current inventory', async () => {
		mocks.lookupBarcode.execute.mockRejectedValue(new Error('404 item not found'));
		const state = createInventoryOverviewState();
		await state.initialize();
		await expect(state.lookupBarcode('missing')).resolves.toBe(false);
		expect(state.lookupError).toMatch(/404|not found|encontrar/i);
		expect(state.items).toEqual([]);
	});

	it('drops a late inventory response after the warehouse generation changes', async () => {
		const pending = deferred<ReturnType<typeof page>>();
		mocks.getInventoryOverview.execute.mockReturnValueOnce(pending.promise);
		const state = createInventoryOverviewState();
		const loading = state.load({ warehouseId: 1 });
		await vi.waitFor(() => expect(mocks.getInventoryOverview.execute).toHaveBeenCalledTimes(1));
		selection.warehouseId = 2;
		selection.generation = notifyWarehouseChanged();
		pending.resolve(page([{ inventoryId: 99, itemId: 9 }]));
		await loading;
		expect(state.items).toEqual([]);
	});

	it('does not publish bins returned after the active warehouse changes', async () => {
		const pending = deferred<{ items: Array<{ id: number; warehouseId: number }> }>();
		mocks.listBins.execute.mockReturnValueOnce(pending.promise);
		const state = createInventoryOverviewState();
		const loading = state.load({ warehouseId: 1 });
		await vi.waitFor(() => expect(mocks.listBins.execute).toHaveBeenCalledTimes(1));
		selection.warehouseId = 2;
		selection.generation = notifyWarehouseChanged();
		pending.resolve({ items: [{ id: 31, warehouseId: 1 }] });
		await loading;
		expect(state.bins).toEqual([]);
		expect(state.items).toEqual([]);
	});

	it('drops a late barcode result after changing warehouse context', async () => {
		const pending = deferred<{ itemId: number; sku: string; itemName: string; upc: string | null }>();
		mocks.lookupBarcode.execute.mockReturnValueOnce(pending.promise);
		const state = createInventoryOverviewState();
		await state.initialize();
		const lookup = state.lookupBarcode('0012');
		selection.warehouseId = 2;
		selection.generation = notifyWarehouseChanged();
		pending.resolve({ itemId: 12, sku: 'SKU-12', itemName: 'Bearing', upc: '0012' });
		await lookup;
		expect(state.itemBarcodeResult).toBeNull();
		expect(mocks.getItemInventory.execute).not.toHaveBeenCalled();
	});

	it('clears previous lookup results immediately when the selected warehouse changes', async () => {
		mocks.lookupBarcode.execute.mockResolvedValue({ itemId: 12, sku: 'SKU-12', itemName: 'Bearing', upc: '0012' });
		const state = createInventoryOverviewState();
		await state.initialize();
		await state.lookupBarcode('0012');
		expect(state.itemBarcodeResult).not.toBeNull();
		selection.warehouseId = 2;
		selection.generation = notifyWarehouseChanged();
		state.invalidate();
		expect(state.itemBarcodeResult).toBeNull();
		expect(state.binContentsResult).toBeNull();
	});
});
