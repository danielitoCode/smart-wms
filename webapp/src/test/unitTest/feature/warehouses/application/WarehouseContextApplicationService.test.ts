import { describe, expect, it, vi } from 'vitest';
import { WarehouseContextApplicationService } from '../../../../../core/feature/warehouses/application/WarehouseContextApplicationService';
import type { Warehouse } from '../../../../../core/feature/warehouses/domain/entity/Warehouse';
import type { WarehouseAuthority } from '../../../../../core/feature/warehouses/domain/context/WarehouseContext';

const catalog: Warehouse[] = [
	{ id: 1, code: 'WH-1', name: 'Warehouse 1', address: null, active: true, createdAt: null },
	{ id: 2, code: 'WH-2', name: 'Warehouse 2', address: null, active: true, createdAt: null }
];
const admin: WarehouseAuthority = { role: 'ADMIN', assignedWarehouseIds: [], allowedPages: [] };
const receivingUser: WarehouseAuthority = {
	role: 'USER', assignedWarehouseIds: [2, 3], allowedPages: ['receiving']
};
const warehouseManager: WarehouseAuthority = {
	role: 'USER', assignedWarehouseIds: [1, 2], allowedPages: ['bins']
};

describe('WarehouseContextApplicationService', () => {
	it('loads the operational catalog and resolves a saved ADMIN selection', async () => {
		const execute = vi.fn().mockResolvedValue(catalog);
		const service = new WarehouseContextApplicationService({ execute });
		const snapshot = await service.load({ authority: admin, savedId: 2 });
		if (snapshot === null) throw new Error('Expected a current warehouse context snapshot');
		expect(execute).toHaveBeenCalledOnce();
		expect(snapshot.activeId).toBe(2);
		expect(snapshot.selectableIds).toEqual([1, 2]);
		expect(snapshot.canSelect).toBe(true);
	});

	it('intersects USER assignments with the server active catalog', () => {
		const service = new WarehouseContextApplicationService({ execute: vi.fn() });
		const snapshot = service.resolve({
			authority: receivingUser, catalog, savedId: 1, previousId: 2
		});
		expect(snapshot.selectableIds).toEqual([2]);
		expect(snapshot.activeId).toBe(2);
		expect(snapshot.canSelect).toBe(false);
	});

	it('does not retain a saved warehouse absent from the active catalog', () => {
		const service = new WarehouseContextApplicationService({ execute: vi.fn() });
		const snapshot = service.resolve({
			authority: warehouseManager, catalog: [catalog[0]], savedId: 2
		});
		expect(snapshot.activeId).toBe(1);
	});

	it('fails closed for an empty operational catalog', () => {
		const service = new WarehouseContextApplicationService({ execute: vi.fn() });
		const snapshot = service.resolve({
			authority: receivingUser, catalog: [], savedId: 2
		});
		expect(snapshot.activeId).toBeNull();
		expect(snapshot.selectableIds).toEqual([]);
	});

	it('rejects USER selection without a master-data selector grant', () => {
		const service = new WarehouseContextApplicationService({ execute: vi.fn() });
		expect(() => service.assertCanSelect({
			authority: receivingUser, warehouseId: 2, selectableIds: [2]
		})).toThrow('Warehouse context selection is not permitted');
	});

	it('rejects IDs outside the authorized active catalog', () => {
		const service = new WarehouseContextApplicationService({ execute: vi.fn() });
		expect(() => service.assertCanSelect({
			authority: warehouseManager, warehouseId: 3, selectableIds: [1, 2]
		})).toThrow();
		expect(() => service.assertActive({
			authority: receivingUser, warehouseId: 3, selectableIds: [2]
		})).toThrow();
	});

	it('requires a resolved active warehouse before dependent operations', () => {
		const service = new WarehouseContextApplicationService({ execute: vi.fn() });
		expect(() => service.assertActive({
			authority: receivingUser, warehouseId: null, selectableIds: []
		})).toThrow('No active warehouse');
	});

	it('discards a catalog response after the application load is invalidated', async () => {
		let finish!: (value: Warehouse[]) => void;
		const execute = vi.fn(() => new Promise<Warehouse[]>((resolve) => { finish = resolve; }));
		const service = new WarehouseContextApplicationService({ execute });
		const pending = service.load({ authority: admin, savedId: 1 });
		service.cancelPendingLoads();
		finish(catalog);
		await expect(pending).resolves.toBeNull();
	});

	it('keeps only the newest result when catalog loads overlap', async () => {
		const resolvers: Array<(value: Warehouse[]) => void> = [];
		const execute = vi.fn(() => new Promise<Warehouse[]>((resolve) => resolvers.push(resolve)));
		const service = new WarehouseContextApplicationService({ execute });
		const first = service.load({ authority: admin, savedId: 1 });
		const second = service.load({ authority: admin, savedId: 2 });
		resolvers[1](catalog);
		await expect(second).resolves.toMatchObject({ activeId: 2 });
		resolvers[0](catalog);
		await expect(first).resolves.toBeNull();
	});

	it('propagates catalog failures so the UI adapter can fail closed', async () => {
		const execute = vi.fn().mockRejectedValue(new Error('catalog unavailable'));
		const service = new WarehouseContextApplicationService({ execute });
		await expect(service.load({ authority: admin, savedId: 1 })).rejects.toThrow('catalog unavailable');
	});
});
