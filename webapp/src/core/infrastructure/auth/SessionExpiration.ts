/**
 * In-memory notification for a protected API request rejected with HTTP 401.
 * The event carries no response body, credentials, identity or authorization data.
 */
type SessionExpiredListener = () => void;

const listeners = new Set<SessionExpiredListener>();

export function subscribeSessionExpired(listener: SessionExpiredListener): () => void {
	listeners.add(listener);
	return () => listeners.delete(listener);
}

export function publishSessionExpired(): void {
	for (const listener of [...listeners]) {
		try {
			listener();
		} catch {
			// One consumer must not prevent other listeners from observing invalidation.
		}
	}
}
