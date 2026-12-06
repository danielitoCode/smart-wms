import { createManagedUsersDependencies } from '../../di/managedUsers.dependencies';
import type {
	ManagedUser,
	ManagedWarehouse,
	CreateManagedUser,
	UpdateManagedUser,
	UserPagePermissions,
} from '../../domain/entity/UserManagement';
import { toUserMessage } from '../../../../infrastructure/errors/ApiError';

type ManagedUsersDependencies = ReturnType<typeof createManagedUsersDependencies>;

export function createManagedUsersState(
	deps: ManagedUsersDependencies = createManagedUsersDependencies(),
) {
	let users = $state<ManagedUser[]>([]);
	let warehouses = $state<ManagedWarehouse[]>([]);
	let loading = $state(false);
	let warehouseLoading = $state(false);
	let saving = $state(false);
	let error = $state<string | null>(null);
	let permissions = $state<UserPagePermissions | null>(null);
	let permissionsUserId: number | null = null;
	let permissionRequestSequence = 0;

	async function load() {
		loading = true;
		error = null;
		try {
			users = await deps.list.execute();
		} catch (cause) {
			error = toUserMessage(cause, 'No se pudieron cargar los usuarios');
		} finally {
			loading = false;
		}
	}

	async function loadWarehouses() {
		warehouseLoading = true;
		try {
			warehouses = await deps.listWarehouses.execute();
		} catch (cause) {
			error = toUserMessage(cause, 'No se pudieron cargar los almacenes');
		} finally {
			warehouseLoading = false;
		}
	}

	async function create(input: CreateManagedUser): Promise<ManagedUser | null> {
		if (saving) return null;
		saving = true;
		error = null;
		try {
			const created = await deps.create.execute(input);
			await load();
			return created;
		} catch (cause) {
			error = toUserMessage(cause, 'No se pudo crear el usuario');
			return null;
		} finally {
			saving = false;
		}
	}

	async function update(input: UpdateManagedUser): Promise<boolean> {
		if (saving) return false;
		saving = true;
		error = null;
		try {
			await deps.update.execute(input);
			await load();
			return true;
		} catch (cause) {
			error = toUserMessage(cause, 'No se pudo actualizar el usuario');
			return false;
		} finally {
			saving = false;
		}
	}

	async function remove(userId: number): Promise<boolean> {
		if (saving) return false;
		saving = true;
		error = null;
		try {
			await deps.remove.execute(userId);
			await load();
			return true;
		} catch (cause) {
			error = toUserMessage(cause, 'No se pudo eliminar el usuario');
			return false;
		} finally {
			saving = false;
		}
	}

	/**
	 * Only the newest permission read may update the shared editor snapshot.
	 * Switching users or closing the editor invalidates every older response.
	 */
	async function loadPermissions(userId: number): Promise<UserPagePermissions | null> {
		const request = ++permissionRequestSequence;
		permissions = null;
		permissionsUserId = userId;
		error = null;
		try {
			const loaded = await deps.getPermissions.execute(userId);
			if (request !== permissionRequestSequence) return null;
			permissions = loaded;
			return loaded;
		} catch (cause) {
			if (request === permissionRequestSequence) {
				permissions = null;
				permissionsUserId = null;
				error = toUserMessage(cause, 'No se pudieron cargar los permisos');
			}
			return null;
		}
	}

	/**
	 * A permission write supersedes an older read for the same editor.
	 * The returned snapshot is committed only while that editor is still active.
	 */
	async function savePermissions(userId: number, pageKeys: string[]): Promise<boolean> {
		if (saving) return false;
		const request = ++permissionRequestSequence;
		saving = true;
		error = null;
		try {
			const saved = await deps.updatePermissions.execute({ userId, pageKeys });
			if (request === permissionRequestSequence && permissionsUserId === userId) {
				permissions = saved;
			}
			return true;
		} catch (cause) {
			if (request === permissionRequestSequence) {
				error = toUserMessage(cause, 'No se pudieron guardar los permisos');
			}
			return false;
		} finally {
			saving = false;
		}
	}

	function clearPermissions() {
		permissionRequestSequence += 1;
		permissions = null;
		permissionsUserId = null;
	}

	return {
		get users() { return users; },
		get warehouses() { return warehouses; },
		get loading() { return loading; },
		get warehouseLoading() { return warehouseLoading; },
		get saving() { return saving; },
		get error() { return error; },
		get permissions() { return permissions; },
		load,
		loadWarehouses,
		create,
		update,
		remove,
		loadPermissions,
		savePermissions,
		clearPermissions,
	};
}
