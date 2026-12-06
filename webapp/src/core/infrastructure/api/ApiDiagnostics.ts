/**
 * Safe diagnostic hooks for HTTP traffic.
 * Never logs cookies, Authorization, CSRF, query strings, or request/response bodies.
 */

export type ApiDiagnosticEvent = {
	requestId: string;
	method: string;
	/** Sanitized pathname only — no origin, query string, or fragment. */
	path: string;
	status?: number;
	durationMs: number;
	ok: boolean;
	code?: string;
	aborted?: boolean;
};

type Listener = (event: ApiDiagnosticEvent) => void;

const listeners = new Set<Listener>();

function sanitizeDiagnosticPath(path: string): string {
	const pathname = path.split(/[?#]/, 1)[0] || '/';
	if (!/^[a-z][a-z0-9+.-]*:\/\//i.test(pathname)) return pathname;
	try {
		return new URL(pathname).pathname || '/';
	} catch {
		return '[redacted-path]';
	}
}

export function subscribeApiDiagnostics(listener: Listener): () => void {
	listeners.add(listener);
	return () => listeners.delete(listener);
}

export function emitApiDiagnostic(event: ApiDiagnosticEvent): void {
	// Sanitize once at the boundary so neither console output nor subscribers
	// can accidentally receive query values (which may contain PII or secrets).
	const safeEvent: ApiDiagnosticEvent = {
		...event,
		path: sanitizeDiagnosticPath(event.path)
	};
	for (const listener of listeners) {
		try {
			listener(safeEvent);
		} catch {
			/* diagnostics must not break the request path */
		}
	}

	// Diagnostic console output is deliberately development-only. Consumers
	// may still subscribe to the sanitized event stream in production.
	if (import.meta.env.DEV && typeof console !== 'undefined' && console.debug) {
		console.debug('[api]', {
			id: safeEvent.requestId,
			method: safeEvent.method,
			path: safeEvent.path,
			status: safeEvent.status,
			ms: safeEvent.durationMs,
			ok: safeEvent.ok,
			code: safeEvent.code,
			aborted: safeEvent.aborted
		});
	}
}

let seq = 0;
export function nextRequestId(): string {
	seq = (seq + 1) % 1_000_000;
	return `req_${Date.now().toString(36)}_${seq}`;
}
