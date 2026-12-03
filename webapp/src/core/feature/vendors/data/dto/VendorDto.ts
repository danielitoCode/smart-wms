import type { PageMetadataDto } from '../../../../infrastructure/api/dto/PageMetadataDto';
export type VendorDto = {
	canonical_id: string;
	external_id: string;
	vendor_name: string | null;
	contact_name: string | null;
	email: string | null;
	phone: string | null;
	billing_address: string | null;
	remit_to_address: string | null;
	tax_id: string | null;
	payment_terms: string | null;
	is_active: boolean | null;
	created_at: string;
	updated_at: string;
};

export type VendorListDto = PageMetadataDto & {
	vendors: VendorDto[];
};

export type VendorMutationDto = {
	vendor_name?: string | null;
	contact_name?: string | null;
	email?: string | null;
	phone?: string | null;
	billing_address?: string | null;
	remit_to_address?: string | null;
	tax_id?: string | null;
	payment_terms?: string | null;
	is_active?: boolean | null;
};
