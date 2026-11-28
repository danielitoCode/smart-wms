import { createAuthDependencies } from '../../di/auth.dependencies';
import { resolveHomePath } from '../../domain/policy/AccessPolicy';
import type { User } from '../../domain/entity/User';
import type { EnsureAuthenticatedResult } from '../../domain/entity/User';
import { authSession } from '#core/infrastructure/auth/AuthSession.ts';
import { authBootHint } from '#core/infrastructure/auth/AuthBootHint.ts';

const deps = createAuthDependencies();

export type AuthLoginNotice = 'session-expired' | 'account-inactive' | 'service-unavailable';

export type SplashOutcome =
	| { kind: 'home'; path: string; user: User }
	| { kind: 'login'; notice: AuthLoginNotice }
	| { kind: 'landing' }
	| { kind: 'error'; message: string };

export type SplashStatus = 'idle' | 'checking' | 'done' | 'error';

type SplashFailureReason = Extract<EnsureAuthenticatedResult, { ok: false }>['reason'];

/** Keep authorization denials distinct from expired sessions during cold-start restoration. */
export function resolveSplashFailureOutcome(
	reason: SplashFailureReason,
	hasKnownSession: boolean
): SplashOutcome {
	switch (reason) {
		case 'inactive':
			return { kind: 'login', notice: 'account-inactive' };
		case 'unauthorized':
			return hasKnownSession
				? { kind: 'login', notice: 'session-expired' }
				: { kind: 'landing' };
		case 'forbidden':
			return { kind: 'error', message: 'No tienes permiso para validar la sesión. Contacta al administrador.' };
		case 'unavailable':
			return hasKnownSession
				? { kind: 'login', notice: 'service-unavailable' }
				: { kind: 'landing' };
	}
}

/**
 * Arranque en `/`:
 * - Sesión válida → vistas internas (home)
 * - Sesión inactiva o expirada (tras login previo) → login con aviso seguro
 * - Sin sesión y sin historial de login en este navegador → landing
 * - Backend inalcanzable en frío anónimo → landing; si hubo sesión conocida → login con aviso
 */
export function createSplashState() {
	let status = $state<SplashStatus>('idle');
	let outcome = $state<SplashOutcome | null>(null);
	let message = $state<string | null>(null);
	let inFlight: Promise<void> | null = null;

	async function bootstrap() {
		if (inFlight) return inFlight;
		inFlight = (async () => {
			status = 'checking';
			message = null;
			outcome = null;
			try {
				const result = await deps.ensureAuthenticated.execute();
				if (result.ok) {
					authBootHint.markKnown();
					const path = resolveHomePath({
						role: result.user.role,
						allowedPages: result.user.allowedPages,
						mustChangePassword: result.user.mustChangePassword
					});
					outcome = { kind: 'home', path, user: result.user };
					status = 'done';
					return;
				}

				const known = authBootHint.hasKnownSession();
				if (result.reason === 'inactive' || result.reason === 'unauthorized') {
					authSession.clear();
				}
				outcome = resolveSplashFailureOutcome(result.reason, known);
				if (outcome.kind === 'error') {
					message = outcome.message;
					status = 'error';
				} else {
					status = 'done';
				}
			} catch {
				// Unexpected client errors are not proof that the HttpOnly session expired.
				message = 'No se pudo validar la sesión. Inténtalo nuevamente.';
				outcome = { kind: 'error', message };
				status = 'error';
			}
		})();

		try {
			await inFlight;
		} finally {
			inFlight = null;
		}
	}

	return {
		get status() {
			return status;
		},
		get outcome() {
			return outcome;
		},
		get message() {
			return message;
		},
		bootstrap
	};
}
