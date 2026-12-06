import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createManagedUsersState } from '../../../../../../core/feature/users/ui/state/managedUsersState.svelte';
import type { UserPagePermissions } from '../../../../../../core/feature/users/domain/entity/UserManagement';
import type { createManagedUsersDependencies } from '../../../../../../core/feature/users/di/managedUsers.dependencies';

type Dependencies = ReturnType<typeof createManagedUsersDependencies>;

function deferred<T>() {
	let resolve!: (value: T) => void;
	let reject!: (reason?: unknown) => void;
	const promise = new Promise<T>((res, rej) => {
		resolve = res;
		reject = rej;
	});
	return { promise, resolve, reject };
}

function permissions(userId: number, pageKeys: string[] = ['inventory']): UserPagePermissions {
	return { userId, role: 'USER', pageKeys, isFullAccess: false };
}

function makeDependencies(): Dependencies {
	return {
		list: { execute: vi.fn(async () => []) },
		listWarehouses: { execute: vi.fn(async () => []) },
		create: { execute: vi.fn() },
		update: { execute: vi.fn() },
		remove: { execute: vi.fn() },
		getPermissions: { execute: vi.fn(async (userId: number) => permissions(userId)) },
		updatePermissions: {
			execute: vi.fn(async ({ userId, pageKeys }: { userId: number; pageKeys: string[] }) =>
				permissions(userId, pageKeys)),
		},
	} as unknown as Dependencies;
}

describe('managed users state — permission request lifecycle', () => {
	let deps: Dependencies;

	beforeEach(() => {
		deps = makeDependencies();
	});

	it('keeps only the newest user permission response when requests overlap', async () => {
		const first = deferred<UserPagePermissions>();
		const second = deferred<UserPagePermissions>();
		vi.mocked(deps.getPermissions.execute)
			.mockImplementationOnce(() => first.promise)
			.mockImplementationOnce(() => second.promise);
		const state = createManagedUsersState(deps);

		const firstRequest = state.loadPermissions(11);
		const secondRequest = state.loadPermissions(22);
		second.resolve(permissions(22, ['users']));
		expect(await secondRequest).toEqual(permissions(22, ['users']));
		first.resolve(permissions(11, ['inventory']));
		expect(await firstRequest).toBeNull();
		expect(state.permissions).toEqual(permissions(22, ['users']));
	});

	it('ignores a stale rejection after a newer permission read succeeds', async () => {
		const first = deferred<UserPagePermissions>();
		const second = deferred<UserPagePermissions>();
		vi.mocked(deps.getPermissions.execute)
			.mockImplementationOnce(() => first.promise)
			.mockImplementationOnce(() => second.promise);
		const state = createManagedUsersState(deps);

		const firstRequest = state.loadPermissions(11);
		const secondRequest = state.loadPermissions(22);
		second.resolve(permissions(22));
		await secondRequest;
		first.reject(new Error('stale request failed'));
		expect(await firstRequest).toBeNull();
		expect(state.permissions).toEqual(permissions(22));
		expect(state.error).toBeNull();
	});

	it('clears and invalidates a permission response when the editor closes', async () => {
		const pending = deferred<UserPagePermissions>();
		vi.mocked(deps.getPermissions.execute).mockReturnValueOnce(pending.promise);
		const state = createManagedUsersState(deps);

		const request = state.loadPermissions(11);
		state.clearPermissions();
		pending.resolve(permissions(11));
		expect(await request).toBeNull();
		expect(state.permissions).toBeNull();
	});

	it('does not let an older permission read overwrite a completed grant save', async () => {
		const pending = deferred<UserPagePermissions>();
		vi.mocked(deps.getPermissions.execute).mockReturnValueOnce(pending.promise);
		const state = createManagedUsersState(deps);

		const read = state.loadPermissions(11);
		await state.savePermissions(11, ['users', 'so-full-edit']);
		pending.resolve(permissions(11, ['inventory']));
		await read;
		expect(state.permissions).toEqual(permissions(11, ['users', 'so-full-edit']));
	});

	it('does not replace a newer editor snapshot when an earlier grant save completes', async () => {
		const save = deferred<UserPagePermissions>();
		vi.mocked(deps.updatePermissions.execute).mockReturnValueOnce(save.promise);
		const state = createManagedUsersState(deps);

		await state.loadPermissions(11);
		const saving = state.savePermissions(11, ['users']);
		await state.loadPermissions(22);
		save.resolve(permissions(11, ['users']));
		await saving;
		expect(state.permissions).toEqual(permissions(22));
	});
});


describe('managed users state — mutation submission guard', () => {
	it('prevents duplicate user creation while the first request is pending', async () => {
		const deps = makeDependencies();
		const pending = deferred<import('../../../../../../core/feature/users/domain/entity/UserManagement').ManagedUser>();
		vi.mocked(deps.create.execute).mockReturnValueOnce(pending.promise);
		const state = createManagedUsersState(deps);
		const input = { username: 'ada', password: 'secret', fullName: 'Ada', role: 'USER' as const, warehouseIds: [], allowedFunctions: [], mustChangePassword: false };

		const first = state.create(input);
		expect(await state.create(input)).toBeNull();
		expect(deps.create.execute).toHaveBeenCalledTimes(1);
		pending.resolve({ userId: 1, username: 'ada', fullName: 'Ada', role: 'USER', warehouseId: null, warehouseIds: [], allowedFunctions: [], isActive: true, mustChangePassword: false, lastLogin: null });
		expect(await first).not.toBeNull();
	});

	it('prevents a second grant write while a permission save is pending', async () => {
		const deps = makeDependencies();
		const pending = deferred<UserPagePermissions>();
		vi.mocked(deps.updatePermissions.execute).mockReturnValueOnce(pending.promise);
		const state = createManagedUsersState(deps);
		const first = state.savePermissions(9, ['inventory']);

		expect(await state.savePermissions(9, ['users'])).toBe(false);
		expect(deps.updatePermissions.execute).toHaveBeenCalledTimes(1);
		pending.resolve(permissions(9, ['inventory']));
		expect(await first).toBe(true);
	});
});
