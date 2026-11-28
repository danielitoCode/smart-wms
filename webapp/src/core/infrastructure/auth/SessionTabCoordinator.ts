/**
 * Cross-tab auth invalidation.
 *
 * Only a non-sensitive invalidation signal is shared. Identity, grants,
 * warehouse context, credentials and cookies never enter this channel.
 */
export const SESSION_INVALIDATION_CHANNEL = 'smartwms.auth';
export const SESSION_INVALIDATION_STORAGE_KEY = 'smartwms.auth.event';

type SessionInvalidationMessage = {
	type: 'session-invalidated';
	eventId: string;
};

type MessageListener = (event: { data: unknown }) => void;
type StorageListener = (event: { key: string | null; newValue: string | null }) => void;

type BroadcastChannelPort = {
	addEventListener(type: 'message', listener: MessageListener): void;
	removeEventListener(type: 'message', listener: MessageListener): void;
	postMessage(message: unknown): void;
	close(): void;
};

type EventTargetPort = {
	addEventListener(type: 'storage', listener: StorageListener): void;
	removeEventListener(type: 'storage', listener: StorageListener): void;
};

type StoragePort = {
	setItem(key: string, value: string): void;
};

export type SessionTabEnvironment = {
	createChannel?: (name: string) => BroadcastChannelPort | null;
	eventTarget?: EventTargetPort | null;
	storage?: StoragePort | null;
	createEventId?: () => string;
};

function createEventId(): string {
	try {
		if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) return crypto.randomUUID();
	} catch {
		// Fall through to a non-secret correlation identifier.
	}
	return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2)}`;
}

function browserEnvironment(): SessionTabEnvironment {
	if (typeof window === 'undefined') return {};
	let storage: StoragePort | null = null;
	try {
		storage = window.localStorage;
	} catch {
		// Storage can be disabled by browser privacy settings.
	}
	return {
		createChannel:
			typeof BroadcastChannel === 'undefined'
				? undefined
				: (name) => new BroadcastChannel(name) as unknown as BroadcastChannelPort,
		eventTarget: window as unknown as EventTargetPort,
		storage
	};
}

function isSessionInvalidationMessage(value: unknown): value is SessionInvalidationMessage {
	if (!value || typeof value !== 'object') return false;
	const candidate = value as Record<string, unknown>;
	return candidate.type === 'session-invalidated'
		&& typeof candidate.eventId === 'string'
		&& candidate.eventId.length > 0
		&& candidate.eventId.length <= 128;
}

export function createSessionTabCoordinator(
	onSessionInvalidated: () => void,
	environment: SessionTabEnvironment = browserEnvironment()
) {
	let channel: BroadcastChannelPort | null = null;
	const seenEventIds = new Set<string>();
	const createId = environment.createEventId ?? createEventId;

	const handleMessage = (value: unknown) => {
		if (!isSessionInvalidationMessage(value) || seenEventIds.has(value.eventId)) return;
		seenEventIds.add(value.eventId);
		// Bound memory in a long-lived tab; old duplicate events are harmless.
		if (seenEventIds.size > 100) {
			const oldest = seenEventIds.values().next().value;
			if (oldest) seenEventIds.delete(oldest);
		}
		onSessionInvalidated();
	};

	const onChannelMessage: MessageListener = (event) => handleMessage(event.data);
	const onStorage: StorageListener = (event) => {
		if (event.key !== SESSION_INVALIDATION_STORAGE_KEY || !event.newValue) return;
		try {
			handleMessage(JSON.parse(event.newValue));
		} catch {
			// Ignore malformed or unrelated storage events.
		}
	};

	try {
		channel = environment.createChannel?.(SESSION_INVALIDATION_CHANNEL) ?? null;
		channel?.addEventListener('message', onChannelMessage);
	} catch {
		channel = null;
	}

	environment.eventTarget?.addEventListener('storage', onStorage);

	return {
		publishSessionInvalidation(): void {
			const message: SessionInvalidationMessage = {
				type: 'session-invalidated',
				eventId: createId()
			};
			try {
				channel?.postMessage(message);
			} catch {
				// The storage signal below is the fallback if BroadcastChannel fails.
			}
			try {
				environment.storage?.setItem(SESSION_INVALIDATION_STORAGE_KEY, JSON.stringify(message));
			} catch {
				// BroadcastChannel remains available when storage is blocked.
			}
		},
		dispose(): void {
			channel?.removeEventListener('message', onChannelMessage);
			channel?.close();
			environment.eventTarget?.removeEventListener('storage', onStorage);
			channel = null;
		}
	};
}
