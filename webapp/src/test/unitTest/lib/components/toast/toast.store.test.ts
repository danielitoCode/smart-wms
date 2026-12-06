import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getToasts, toast } from '../../../../../lib/components/toast/toast.store';

describe('toast store', () => {
	beforeEach(() => {
		vi.useFakeTimers();
		toast.dismiss();
	});

	afterEach(() => {
		toast.dismiss();
		vi.useRealTimers();
		vi.unstubAllGlobals();
	});

	it('supports the four user-facing notification variants', () => {
		toast.success('Saved');
		toast.error('Failed');
		toast.warning('Attention');
		toast.info('Information');

		expect(getToasts().map((item) => item.type)).toEqual([
			'success',
			'error',
			'warning',
			'info'
		]);
	});

	it('updates a notification with the same dedupe key instead of adding a duplicate', () => {
		const firstId = toast.success('Saving', { dedupeKey: 'order-save' });
		const secondId = toast.error('Could not save', {
			dedupeKey: 'order-save',
			id: 'different-id',
			description: 'Try again'
		});

		expect(secondId).toBe(firstId);
		expect(getToasts()).toHaveLength(1);
		expect(getToasts()[0]).toMatchObject({
			id: firstId,
			type: 'error',
			title: 'Could not save',
			description: 'Try again'
		});
	});

	it('resets the auto-dismiss timer when an active notification is updated', () => {
		// The store intentionally skips timers during SSR; emulate a browser for this test.
		vi.stubGlobal('window', {});
		toast.info('Initial', { dedupeKey: 'sync', duration: 1000 });
		vi.advanceTimersByTime(800);

		toast.success('Completed', { dedupeKey: 'sync', duration: 1000 });
		vi.advanceTimersByTime(300);
		expect(getToasts()).toHaveLength(1);
		expect(getToasts()[0].title).toBe('Completed');

		vi.advanceTimersByTime(700);
		expect(getToasts()).toHaveLength(0);
	});

	it('supports manual dismissal and clears the associated timer', () => {
		const id = toast.warning('Review this', { duration: 2000 });
		toast.dismiss(id);

		expect(getToasts()).toHaveLength(0);
		vi.advanceTimersByTime(2500);
		expect(getToasts()).toHaveLength(0);
	});

	it('clears all notifications and their deduplication keys', () => {
		const previousId = toast.info('First', { dedupeKey: 'refresh' });
		toast.dismiss();
		const nextId = toast.info('Second', { dedupeKey: 'refresh' });

		expect(nextId).not.toBe(previousId);
		expect(getToasts()).toHaveLength(1);
		expect(getToasts()[0].title).toBe('Second');
	});

	it('transitions promise notifications from loading to success using the same ID', async () => {
		const pending = toast.promise(Promise.resolve('ok'), {
			loading: 'Working',
			success: 'Completed',
			error: 'Failed'
		});

		const loadingId = getToasts()[0].id;
		await pending;
		await Promise.resolve();

		expect(getToasts()).toHaveLength(1);
		expect(getToasts()[0]).toMatchObject({
			id: loadingId,
			type: 'success',
			title: 'Completed'
		});
	});

	it('can enqueue notifications during SSR without accessing window', () => {
		vi.stubGlobal('window', undefined);

		expect(() => toast.success('Server-side event')).not.toThrow();
		expect(getToasts()).toHaveLength(1);
	});
});
