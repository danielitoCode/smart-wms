import type { PageMetadataDto } from '../../../../infrastructure/api/dto/PageMetadataDto';

/** Exact JSON shape returned by GET/POST/PUT /api/admin/users. */
export type ManagedUserDto = {
	user_id: number;
	username: string;
	full_name: string;
	role: 'ADMIN' | 'USER';
	warehouse_id: number | null;
	warehouse_ids: number[] | null;
	allowed_functions: string[] | null;
	is_active: boolean;
	must_change_password: boolean;
	created_at?: string | null;
	last_login?: string | null;
};

/** GET/PUT /api/admin/users/:id/permissions response. */
export type UserPermissionsDto = {
	user_id: number;
	role: 'ADMIN' | 'USER';
	/** Includes page keys and override keys; ADMIN receives the full catalog. */
	page_keys: string[];
	is_full_access: boolean;
};

/** GET /api/admin/users returns a paginated envelope, not a bare array. */
export type ManagedUsersListDto = PageMetadataDto & {
	users: ManagedUserDto[];
};

export type CreateManagedUserRequestDto = {
	username: string;
	password: string;
	full_name: string;
	role: 'ADMIN' | 'USER';
	warehouse_id: number | null;
	warehouse_ids: number[];
	allowed_functions: string[];
	must_change_password: boolean;
};

export type UpdateManagedUserRequestDto = Partial<{
	full_name: string;
	role: 'ADMIN' | 'USER';
	warehouse_id: number | null;
	warehouse_ids: number[];
	allowed_functions: string[];
	is_active: boolean;
	must_change_password: boolean;
	password: string;
}>;

export type UpdateUserPermissionsRequestDto = { page_keys: string[] };

export type ManagedWarehouseDto = { warehouse_id:number; warehouse_code:string; warehouse_name:string; is_active?:boolean };
