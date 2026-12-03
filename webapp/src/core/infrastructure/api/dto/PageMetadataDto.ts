/**
 * Shared wire metadata for Flask offset/page-based list endpoints.
 *
 * Collection names and endpoint-specific cursor contracts remain in their
 * feature DTOs. Do not use this type for cursor/has_next responses.
 */
export type PageMetadataDto = {
	total: number;
	page: number;
	per_page: number;
	pages: number;
};
