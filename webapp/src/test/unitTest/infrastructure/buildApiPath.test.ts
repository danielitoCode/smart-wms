import { describe, expect, it } from 'vitest';
import { buildApiPath } from '../../../core/infrastructure/api/buildApiPath';

describe('buildApiPath', () => {
	it('serializes strings, numbers, booleans and repeated array values consistently', () => {
		expect(buildApiPath('/api/items', {
			q: 'A 01', page: 2, active: false, tags: ['one', 'two'],
			empty: '', missing: undefined, nullable: null
		})).toBe('/api/items?q=A+01&page=2&active=false&tags=one&tags=two');
	});

	it('appends shared query values to an existing query string', () => {
		expect(buildApiPath('/api/items?status=OPEN', { page: 2 })).toBe('/api/items?status=OPEN&page=2');
	});

	it('leaves the path unchanged when every optional value is omitted', () => {
		expect(buildApiPath('/api/items', { q: '', page: undefined, active: null })).toBe('/api/items');
	});
});
