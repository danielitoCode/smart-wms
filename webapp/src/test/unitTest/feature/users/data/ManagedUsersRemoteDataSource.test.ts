import { describe, expect, it, vi } from 'vitest';
import type { ApiClient } from '../../../../../core/infrastructure/api/ApiClient';
import { ManagedUsersRemoteDataSource } from '../../../../../core/feature/users/data/datasource/ManagedUsersRemoteDataSource';

describe('ManagedUsersRemoteDataSource', () => {
  it('uses the shared pagination query contract while loading every users page', async () => {
    const user = (user_id: number) => ({
      user_id, username: 'user-' + user_id, full_name: 'User ' + user_id,
      role: 'USER' as const, warehouse_id: null, warehouse_ids: [],
      allowed_functions: [], is_active: true, must_change_password: false
    });
    const get = vi.fn()
      .mockResolvedValueOnce({ users: [user(1)], total: 1001, page: 1, per_page: 1000, pages: 2 })
      .mockResolvedValueOnce({ users: [user(1001)], total: 1001, page: 2, per_page: 1000, pages: 2 });
    const source = new ManagedUsersRemoteDataSource({ get } as unknown as ApiClient);

    await expect(source.list()).resolves.toEqual([user(1), user(1001)]);
    expect(get).toHaveBeenNthCalledWith(1, '/api/admin/users', { query: { page: 1, per_page: 1000 } });
    expect(get).toHaveBeenNthCalledWith(2, '/api/admin/users', { query: { page: 2, per_page: 1000 } });
  });
});
