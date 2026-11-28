import { describe, expect, it } from 'vitest';
import { resolveSplashFailureOutcome } from '../../../../../../core/feature/auth/ui/state/splashState.svelte';

describe('resolveSplashFailureOutcome', () => {
	it('sends a known expired session to login with an explicit notice', () => {
		expect(resolveSplashFailureOutcome('unauthorized', true)).toEqual({
			kind: 'login',
			notice: 'session-expired'
		});
	});

	it('keeps a first-time anonymous visitor on the landing page after 401', () => {
		expect(resolveSplashFailureOutcome('unauthorized', false)).toEqual({ kind: 'landing' });
	});

	it('reports inactive accounts explicitly', () => {
		expect(resolveSplashFailureOutcome('inactive', false)).toEqual({
			kind: 'login',
			notice: 'account-inactive'
		});
	});

	it('does not convert a 403 into an expired-session login redirect', () => {
		expect(resolveSplashFailureOutcome('forbidden', true)).toEqual({
			kind: 'error',
			message: 'No tienes permiso para validar la sesión. Contacta al administrador.'
		});
		expect(resolveSplashFailureOutcome('forbidden', false).kind).toBe('error');
	});

	it('preserves the distinction between known and first-time sessions when the service is unavailable', () => {
		expect(resolveSplashFailureOutcome('unavailable', true)).toEqual({
			kind: 'login',
			notice: 'service-unavailable'
		});
		expect(resolveSplashFailureOutcome('unavailable', false)).toEqual({ kind: 'landing' });
	});
});
