import { afterEach, describe, expect, it, vi } from 'vitest';
import { emitApiDiagnostic, subscribeApiDiagnostics } from '../../../core/infrastructure/api/ApiDiagnostics';

afterEach(() => {
	vi.unstubAllEnvs();
	vi.restoreAllMocks();
});

const event = {
	requestId: 'req_test_1',
	method: 'GET',
	path: '/api/items?q=customer%40example.com&token=private#details',
	status: 200,
	durationMs: 12,
	ok: true
};

describe('ApiDiagnostics', () => {
	it('removes query strings and fragments before notifying subscribers', () => {
		const listener = vi.fn();
		const unsubscribe = subscribeApiDiagnostics(listener);

		emitApiDiagnostic(event);
		unsubscribe();

		expect(listener).toHaveBeenCalledOnce();
		expect(listener).toHaveBeenCalledWith(expect.objectContaining({ path: '/api/items' }));
		expect(JSON.stringify(listener.mock.calls[0][0])).not.toMatch(/customer|example|private|token/i);
	});

	it('removes the origin from absolute paths before notifying subscribers', () => {
		const listener = vi.fn();
		const unsubscribe = subscribeApiDiagnostics(listener);

		emitApiDiagnostic({ ...event, path: 'https://api.example.test/api/items?access_token=secret' });
		unsubscribe();

		expect(listener).toHaveBeenCalledWith(expect.objectContaining({ path: '/api/items' }));
	});

	it('does not write diagnostics to the console in production', () => {
		vi.stubEnv('DEV', false);
		const debug = vi.spyOn(console, 'debug').mockImplementation(() => undefined);

		emitApiDiagnostic(event);

		expect(debug).not.toHaveBeenCalled();
	});

	it('writes only sanitized diagnostic fields to the console in development', () => {
		vi.stubEnv('DEV', true);
		const debug = vi.spyOn(console, 'debug').mockImplementation(() => undefined);

		emitApiDiagnostic(event);

		expect(debug).toHaveBeenCalledOnce();
		const payload = JSON.stringify(debug.mock.calls[0]);
		expect(payload).toContain('/api/items');
		expect(payload).not.toMatch(/customer|example|private|token/i);
	});

	it('isolates subscriber failures from the request path and other subscribers', () => {
		const first = vi.fn(() => {
			throw new Error('subscriber failure');
		});
		const second = vi.fn();
		const unsubscribeFirst = subscribeApiDiagnostics(first);
		const unsubscribeSecond = subscribeApiDiagnostics(second);

		expect(() => emitApiDiagnostic(event)).not.toThrow();
		expect(first).toHaveBeenCalledOnce();
		expect(second).toHaveBeenCalledOnce();

		unsubscribeFirst();
		unsubscribeSecond();
	});
});
