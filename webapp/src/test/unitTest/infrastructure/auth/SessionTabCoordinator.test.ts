import { describe, expect, it, vi } from 'vitest';
import {
	createSessionTabCoordinator,
	SESSION_INVALIDATION_CHANNEL,
	SESSION_INVALIDATION_STORAGE_KEY,
	type SessionTabEnvironment
} from '../../../../core/infrastructure/auth/SessionTabCoordinator';

class FakeChannel {
	listeners = new Set<(event: { data: unknown }) => void>();
	posted: unknown[] = [];
	closed = false;

	addEventListener(_type: 'message', listener: (event: { data: unknown }) => void) {
		this.listeners.add(listener);
	}
	removeEventListener(_type: 'message', listener: (event: { data: unknown }) => void) {
		this.listeners.delete(listener);
	}
	postMessage(message: unknown) {
		this.posted.push(message);
	}
	close() {
		this.closed = true;
	}
	receive(data: unknown) {
		for (const listener of this.listeners) listener({ data });
	}
}

class FakeEventTarget {
	listeners = new Set<(event: { key: string | null; newValue: string | null }) => void>();
	addEventListener(_type: 'storage', listener: (event: { key: string | null; newValue: string | null }) => void) {
		this.listeners.add(listener);
	}
	removeEventListener(_type: 'storage', listener: (event: { key: string | null; newValue: string | null }) => void) {
		this.listeners.delete(listener);
	}
	dispatch(event: { key: string | null; newValue: string | null }) {
		for (const listener of this.listeners) listener(event);
	}
}

describe('SessionTabCoordinator', () => {
	it('listens on BroadcastChannel and ignores duplicate or malformed events', () => {
		const channel = new FakeChannel();
		const onInvalidated = vi.fn();
		const environment: SessionTabEnvironment = {
			createChannel: (name) => {
				expect(name).toBe(SESSION_INVALIDATION_CHANNEL);
				return channel;
			}
		};
		const coordinator = createSessionTabCoordinator(onInvalidated, environment);
		const event = { type: 'session-invalidated', eventId: 'event-1' };

		channel.receive(event);
		channel.receive(event);
		channel.receive({ type: 'session-invalidated' });
		channel.receive({ type: 'profile-updated', eventId: 'event-2' });

		expect(onInvalidated).toHaveBeenCalledOnce();
		coordinator.dispose();
		expect(channel.closed).toBe(true);
		expect(channel.listeners.size).toBe(0);
	});

	it('uses the storage event fallback and validates its payload', () => {
		const target = new FakeEventTarget();
		const onInvalidated = vi.fn();
		const coordinator = createSessionTabCoordinator(onInvalidated, {
			eventTarget: target,
			createChannel: () => null
		});

		target.dispatch({ key: 'unrelated', newValue: '{"type":"session-invalidated","eventId":"x"}' });
		target.dispatch({ key: SESSION_INVALIDATION_STORAGE_KEY, newValue: 'not-json' });
		target.dispatch({
			key: SESSION_INVALIDATION_STORAGE_KEY,
			newValue: JSON.stringify({ type: 'session-invalidated', eventId: 'storage-event-1' })
		});

		expect(onInvalidated).toHaveBeenCalledOnce();
		coordinator.dispose();
		expect(target.listeners.size).toBe(0);
	});

	it('publishes only a non-sensitive invalidation message through both transports', () => {
		const channel = new FakeChannel();
		const values = new Map<string, string>();
		const coordinator = createSessionTabCoordinator(vi.fn(), {
			createChannel: () => channel,
			storage: { setItem: (key, value) => values.set(key, value) },
			createEventId: () => 'deterministic-event'
		});

		coordinator.publishSessionInvalidation();

		expect(channel.posted).toEqual([
			{ type: 'session-invalidated', eventId: 'deterministic-event' }
		]);
		expect(JSON.parse(values.get(SESSION_INVALIDATION_STORAGE_KEY) ?? '{}')).toEqual({
			type: 'session-invalidated',
			eventId: 'deterministic-event'
		});
		expect(values.get(SESSION_INVALIDATION_STORAGE_KEY)).not.toContain('token');
		expect(values.get(SESSION_INVALIDATION_STORAGE_KEY)).not.toContain('user');
		coordinator.dispose();
	});
});
