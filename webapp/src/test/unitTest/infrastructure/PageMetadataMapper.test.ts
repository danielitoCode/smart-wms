import { describe, expect, it } from 'vitest';
import { PageMetadataMapper } from '../../../core/infrastructure/api/mapper/PageMetadataMapper';

describe('PageMetadataMapper', () => {
	it('maps Flask pagination metadata to the shared application shape', () => {
		expect(PageMetadataMapper.toDomain({
			total: 101,
			page: 3,
			per_page: 25,
			pages: 5
		})).toEqual({
			total: 101,
			page: 3,
			perPage: 25,
			pages: 5
		});
	});

	it('preserves the backend empty-result page convention', () => {
		expect(PageMetadataMapper.toDomain({
			total: 0,
			page: 1,
			per_page: 50,
			pages: 1
		})).toEqual({
			total: 0,
			page: 1,
			perPage: 50,
			pages: 1
		});
	});
});
