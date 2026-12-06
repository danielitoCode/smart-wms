import { beforeEach, describe, expect, it, vi } from 'vitest';

const { dependencies } = vi.hoisted(() => ({
	dependencies: {
		detail: { execute: vi.fn() },
		list: { execute: vi.fn() },
		pending: { execute: vi.fn() },
		createDirect: { execute: vi.fn() },
		approve: { execute: vi.fn() },
		reject: { execute: vi.fn() }
	}
}));

vi.mock('../../../../../../core/feature/inventory-adjustments/di/inventoryAdjustments.dependencies', () => ({
	createInventoryAdjustmentsDependencies: () => dependencies
}));

import { createInventoryAdjustmentsState } from '../../../../../../core/feature/inventory-adjustments/ui/state/inventoryAdjustmentsState.svelte';

const adjustment = {
	adjustmentId: 7,
	itemId: 2,
	binId: 3,
	warehouseId: 1,
	type: 'REMOVE' as const,
	quantityChange: -2,
	reasonCode: 'DAMAGE',
	reasonDetail: 'Damaged units',
	status: 'PENDING' as const,
	adjustedBy: 'operator',
	adjustedAt: null,
	cycleCountId: null
};

function deferred<T>() {
	let resolve!: (value: T) => void;
	let reject!: (reason?: unknown) => void;
	const promise = new Promise<T>((res, rej) => {
		resolve = res;
		reject = rej;
	});
	return { promise, resolve, reject };
}

describe('Inventory adjustments state — request invalidation', () => {
	beforeEach(() => {
		vi.clearAllMocks();
		dependencies.list.execute.mockResolvedValue([adjustment]);
		dependencies.pending.execute.mockResolvedValue([adjustment]);
	});

	it('clear resets rows, loading, error and pending filter state', async () => {
		const state = createInventoryAdjustmentsState();
		await state.load(1, { pendingOnly: true });

		expect(state.rows).toEqual([adjustment]);
		expect(state.pendingOnly).toBe(true);

		dependencies.detail.execute.mockRejectedValueOnce(new Error('detail failed'));
		await state.getDetail(7, 1);
		expect(state.error).not.toBeNull();

		state.clear();

		expect(state.rows).toEqual([]);
		expect(state.loading).toBe(false);
		expect(state.error).toBeNull();
		expect(state.pendingOnly).toBe(false);
	});

	it('discards a successful response that resolves after clear', async () => {
		const request = deferred<typeof adjustment[]>();
		dependencies.list.execute.mockReturnValueOnce(request.promise);
		const state = createInventoryAdjustmentsState();

		const loading = state.load(1);
		expect(state.loading).toBe(true);

		state.clear();
		request.resolve([adjustment]);
		await loading;

		expect(state.rows).toEqual([]);
		expect(state.loading).toBe(false);
		expect(state.error).toBeNull();
	});

	it('discards a rejection from a request invalidated by clear', async () => {
		const request = deferred<typeof adjustment[]>();
		dependencies.list.execute.mockReturnValueOnce(request.promise);
		const state = createInventoryAdjustmentsState();

		const loading = state.load(1);
		state.clear();
		request.reject(new Error('late network failure'));
		await loading;

		expect(state.rows).toEqual([]);
		expect(state.loading).toBe(false);
		expect(state.error).toBeNull();
	});

	it('discards an adjustment detail response that resolves after clear', async () => {
		const request = deferred<typeof adjustment>();
		dependencies.detail.execute.mockReturnValueOnce(request.promise);
		const state = createInventoryAdjustmentsState();

		const detail = state.getDetail(7, 1);
		state.clear();
		request.resolve(adjustment);
		await expect(detail).resolves.toBeNull();

		expect(state.error).toBeNull();
	});

	it('only commits the newest response when requests overlap', async () => {
		const first = deferred<typeof adjustment[]>();
		const second = deferred<typeof adjustment[]>();
		dependencies.list.execute
			.mockReturnValueOnce(first.promise)
			.mockReturnValueOnce(second.promise);
		const state = createInventoryAdjustmentsState();

		const firstLoad = state.load(1);
		const secondLoad = state.load(2);
		const newest = { ...adjustment, adjustmentId: 22, warehouseId: 2 };
		second.resolve([newest]);
		await secondLoad;
		first.resolve([adjustment]);
		await firstLoad;

		expect(state.rows).toEqual([newest]);
		expect(state.loading).toBe(false);
	});
});


describe('Inventory adjustments state — duplicate mutation guard', () => {
	it('prevents duplicate direct adjustments while the first write is pending', async () => {
		const request = deferred<void>();
		dependencies.createDirect.execute.mockReturnValueOnce(request.promise);
		const state = createInventoryAdjustmentsState();
		const input = { itemId: 2, binId: 3, type: 'REMOVE' as const, quantityChange: -2, reasonCode: 'DAMAGE', reasonDetail: 'Damaged' };

		const first = state.createDirect(input, 1);
		expect(await state.createDirect(input, 1)).toBe(false);
		expect(dependencies.createDirect.execute).toHaveBeenCalledTimes(1);
		request.resolve();
		expect(await first).toBe(true);
	});
});
