import type { PageMetadataDto } from '../dto/PageMetadataDto';

export type PageMetadata = {
	total: number;
	page: number;
	perPage: number;
	pages: number;
};

/** Maps only the common page metadata; feature mappers own collection mapping. */
export const PageMetadataMapper = {
	toDomain(dto: PageMetadataDto): PageMetadata {
		return {
			total: dto.total,
			page: dto.page,
			perPage: dto.per_page,
			pages: dto.pages
		};
	}
};
