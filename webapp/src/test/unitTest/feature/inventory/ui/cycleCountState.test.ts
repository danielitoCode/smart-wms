import { beforeEach, describe, expect, it, vi } from 'vitest';

const mocks = vi.hoisted(() => ({
	createCycleCount: { execute: vi.fn() },
	getCycleCount: { execute: vi.fn() },
	submitCycleCount: { execute: vi.fn() }
}));

vi.mock('../../../../../core/feature/inventory/di/inventory.dependencies', () => ({
	createInventoryDependencies: () => mocks
}));

import { createCycleCountState } from '../../../../../core/feature/inventory/ui/state/cycleCountState.svelte';
import type { WarehouseSelectionState } from '../../../../../core/feature/warehouses/ui/state/warehouseSelectionState.svelte';

function selection(activeId: number | null): WarehouseSelectionState {
	return {
		get warehouseId() { return activeId; },
		get initialized() { return true; },
		get generation() { return 1; },
		requireWarehouseId: () => {
			if (activeId == null) throw new Error('No active warehouse');
			return activeId;
		}
	} as unknown as WarehouseSelectionState;
}

describe('Cycle Count shared warehouse context', () => {
	beforeEach(() => {
		vi.clearAllMocks();
		mocks.createCycleCount.execute.mockResolvedValue([{
			countId: 41, warehouseId: 12, binId: 3, binCode: 'A-03',
			status: 'PENDING', lineCount: 1, assignedTo: null
		}]);
		mocks.getCycleCount.execute.mockResolvedValue({
			countId: 41, warehouseId: 12, binId: 3, binCode: 'A-03',
			binBarcode: null, status: 'PENDING', assignedTo: null, createdAt: null,
			showExpected: false, lines: []
		});
	});

	it('creates counts only in the shared active warehouse', async () => {
		const state = createCycleCountState(selection(12));
		state.setBinIdsInput('3');
		await expect(state.create()).resolves.toBe(true);
		expect(mocks.createCycleCount.execute).toHaveBeenCalledWith(12, [3]);
		expect(state.warehouseId).toBe(12);
	});

	it('fails closed without an authorized active warehouse', async () => {
		const state = createCycleCountState(selection(null));
		state.setBinIdsInput('3');
		await expect(state.create()).resolves.toBe(false);
		expect(mocks.createCycleCount.execute).not.toHaveBeenCalled();
		expect(state.created).toEqual([]);
	});

	it('clears counts and details when the shared warehouse changes', async () => {
		const state = createCycleCountState(selection(12));
		state.setBinIdsInput('3');
		await state.create();
		expect(state.created).toHaveLength(1);
		state.resetForWarehouseChange();
		expect(state.created).toEqual([]);
		expect(state.detail).toBeNull();
		expect(state.selectedCountId).toBeNull();
		expect(state.countsByLine).toEqual({});
		expect(state.binIdsInput).toBe('');
	});
	it('rejects a count detail that belongs to another warehouse', async () => {
		mocks.getCycleCount.execute.mockResolvedValueOnce({
			countId: 41, warehouseId: 99, binId: 3, binCode: 'OTHER',
			binBarcode: null, status: 'PENDING', assignedTo: null, createdAt: null,
			showExpected: false, lines: []
		});
		const state = createCycleCountState(selection(12));
		await expect(state.loadDetail(41)).resolves.toBe(false);
		expect(state.detail).toBeNull();
		expect(state.error).toContain('almacén activo');
	});

});
