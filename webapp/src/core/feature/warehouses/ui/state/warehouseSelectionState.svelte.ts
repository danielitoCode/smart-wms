import { createWarehousesDependencies } from '../../di/warehouses.dependencies';
import { WarehouseContextApplicationService } from '../../application/WarehouseContextApplicationService';
import type { Warehouse } from '../../domain/entity/Warehouse';
import type { WarehouseAuthority } from '../../domain/context/WarehouseContext';
import type { AuthUser } from '../../../../infrastructure/auth/AuthSession';
import {
	beginWarehouseScopedRequest,
	getWarehouseGeneration,
	notifyWarehouseChanged
} from '../../../../infrastructure/warehouse/WarehouseRequestScope';

const deps = createWarehousesDependencies();
const contextApplication = new WarehouseContextApplicationService(deps.listWarehouses);
const STORAGE_KEY = 'sentry_warehouse_id';

function readSavedId(): number | null {
	if (typeof sessionStorage === 'undefined') return null;
	const raw = sessionStorage.getItem(STORAGE_KEY);
	const id = raw ? Number(raw) : NaN;
	return Number.isInteger(id) && id > 0 ? id : null;
}

function persistId(id: number | null) {
	if (typeof sessionStorage === 'undefined') return;
	if (id == null) sessionStorage.removeItem(STORAGE_KEY);
	else sessionStorage.setItem(STORAGE_KEY, String(id));
}

function sameIds(a: readonly number[], b: readonly number[]): boolean {
	return a.length === b.length && a.every((id, index) => id === b[index]);
}

function buildAuthority(user: AuthUser | null): WarehouseAuthority {
	return {
		role: user?.role ?? 'USER',
		assignedWarehouseIds: [...(user?.warehouseIds ?? [])],
		allowedPages: user?.allowedPages ?? []
	};
}

/**
 * Reactive presentation adapter for the active warehouse context.
 * Application owns catalog resolution and authorization orchestration;
 * this state owns Svelte reactivity, sessionStorage and request notifications.
 */
export function createWarehouseSelectionState() {
	let warehouses = $state<Warehouse[]>([]);
	let warehouseId = $state<number | null>(null);
	let canSelect = $state(false);
	let loading = $state(false);
	let error = $state<string | null>(null);
	let catalogLoadFailed = false;
	let initialized = $state(false);
	let selectableIds = $state<number[]>([]);
	let authorityRole = $state('USER');
	let assignedIds = $state<number[]>([]);
	let allowedPages = $state<string[]>([]);
	let generation = $state(0);
	let loadEpoch = 0;

	function applyActiveId(next: number | null, opts?: { silent?: boolean }) {
		const prev = warehouseId;
		warehouseId = next;
		persistId(next);
		if (!opts?.silent && prev !== next) {
			generation = notifyWarehouseChanged();
		} else {
			generation = getWarehouseGeneration();
		}
	}

	async function load(user: AuthUser | null) {
		const epoch = ++loadEpoch;
		loading = true;
		error = null;
		const authority = buildAuthority(user);
		authorityRole = authority.role;
		assignedIds = [...authority.assignedWarehouseIds];
		allowedPages = [...authority.allowedPages];
		canSelect = contextApplication.canSelect(authority);

		try {
			// The Application service uses the operational, server-scoped catalog.
			// Never substitute fabricated warehouse labels or trust a saved ID alone.
			const snapshot = await contextApplication.load({
				authority,
				savedId: readSavedId(),
				previousId: warehouseId
			});
			if (epoch !== loadEpoch || snapshot == null) return;

			catalogLoadFailed = false;
			warehouses = snapshot.catalog;
			selectableIds = snapshot.selectableIds;
			canSelect = snapshot.canSelect;
			applyActiveId(snapshot.activeId, { silent: !initialized });
			if (snapshot.activeId == null) {
				error = authority.role === 'ADMIN'
					? 'No hay almacenes activos disponibles.'
					: 'No tienes almacenes activos asignados.';
			}
			initialized = true;
		} catch {
			if (epoch !== loadEpoch) return;
			catalogLoadFailed = true;
			warehouses = [];
			selectableIds = [];
			applyActiveId(null);
			error = 'No se pudo validar el catálogo de almacenes. Las operaciones que requieren un almacén quedan bloqueadas.';
			initialized = true;
		} finally {
			if (epoch === loadEpoch) loading = false;
		}
	}

	async function syncFromUser(user: AuthUser | null) {
		if (!user) {
			loadEpoch += 1;
			contextApplication.cancelPendingLoads();
			loading = false;
			authorityRole = 'USER';
			assignedIds = [];
			allowedPages = [];
			canSelect = false;
			warehouses = [];
			selectableIds = [];
			applyActiveId(null);
			initialized = false;
			catalogLoadFailed = false;
			error = null;
			return;
		}
		const nextAuthority = buildAuthority(user);
		const scopeChanged =
			nextAuthority.role !== authorityRole ||
			!sameIds(nextAuthority.assignedWarehouseIds, assignedIds);
		if (!initialized || scopeChanged || catalogLoadFailed) {
			await load(user);
			return;
		}

		authorityRole = nextAuthority.role;
		assignedIds = [...nextAuthority.assignedWarehouseIds];
		allowedPages = [...nextAuthority.allowedPages];
		const snapshot = contextApplication.resolve({
			authority: nextAuthority,
			catalog: warehouses,
			savedId: readSavedId(),
			previousId: warehouseId
		});
		canSelect = snapshot.canSelect;
		selectableIds = snapshot.selectableIds;
		if (warehouseId !== snapshot.activeId) {
			applyActiveId(snapshot.activeId);
		} else {
			persistId(warehouseId);
		}
		if (warehouseId == null && selectableIds.length === 0) {
			error = 'No tienes almacenes activos asignados.';
		} else {
			error = null;
		}
	}

	function select(id: number) {
		try {
			contextApplication.assertCanSelect({
				authority: {
					role: authorityRole,
					assignedWarehouseIds: assignedIds,
					allowedPages
				},
				warehouseId: id,
				selectableIds
			});
		} catch {
			return;
		}
		if (warehouseId === id) return;
		applyActiveId(id);
	}

	async function reload(user: AuthUser | null) {
		initialized = false;
		await load(user);
	}

	function beginScopedRequest() {
		return beginWarehouseScopedRequest();
	}

	function requireWarehouseId(): number {
		return contextApplication.assertActive({
			authority: {
				role: authorityRole,
				assignedWarehouseIds: assignedIds,
				allowedPages
			},
			warehouseId,
			selectableIds
		});
	}

	return {
		get warehouses() { return warehouses; },
		get warehouseId() { return warehouseId; },
		get canSelect() { return canSelect; },
		get loading() { return loading; },
		get error() { return error; },
		get initialized() { return initialized; },
		get selectableIds() { return selectableIds; },
		get generation() { return generation; },
		load,
		reload,
		syncFromUser,
		select,
		beginScopedRequest,
		requireWarehouseId
	};
}

export type WarehouseSelectionState = ReturnType<typeof createWarehouseSelectionState>;
