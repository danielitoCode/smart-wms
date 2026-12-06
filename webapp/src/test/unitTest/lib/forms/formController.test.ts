import { describe, expect, it, vi } from 'vitest';
import { createFormController } from '../../../../lib/forms/formController.svelte';

type Values = { name: string; email: string };

function createController(onSubmit = vi.fn(async (_values: Values) => Promise.resolve())) {
	return createFormController<Values>({
		initialValues: { name: '', email: '' },
		validate: (values) => ({
			...(values.name.trim() ? {} : { name: 'Required' }),
			...(values.email.includes('@') ? {} : { email: 'Invalid email' })
		}),
		onSubmit,
		toErrorMessage: () => 'Save failed'
	});
}

function deferred<T>() {
	let resolve!: (value: T) => void;
	let reject!: (reason?: unknown) => void;
	const promise = new Promise<T>((res, rej) => { resolve = res; reject = rej; });
	return { promise, resolve, reject };
}

describe('createFormController', () => {
	it('tracks dirty fields and reports validation errors before submit', async () => {
		const submit = vi.fn(async (_values: Values) => undefined);
		const form = createController(submit);
		form.setField('name', 'Ada');

		expect(form.dirty).toBe(true);
		expect(form.status).toBe('dirty');
		expect(await form.submit()).toBe(false);
		expect(form.status).toBe('invalid');
		expect(form.fieldErrors).toEqual({ email: 'Invalid email' });
		expect(submit).not.toHaveBeenCalled();
	});

	it('submits once and rejects duplicate submissions while pending', async () => {
		const request = deferred<void>();
		const submit = vi.fn(() => request.promise);
		const form = createController(submit);
		form.setField('name', 'Ada');
		form.setField('email', 'ada@example.test');

		const first = form.submit();
		expect(form.status).toBe('submitting');
		expect(form.submitting).toBe(true);
		expect(await form.submit()).toBe(false);
		expect(submit).toHaveBeenCalledTimes(1);

		request.resolve();
		expect(await first).toBe(true);
		expect(form.status).toBe('success');
		expect(form.dirty).toBe(false);
	});

	it('keeps an async failure in error state and exposes a safe message', async () => {
		const form = createController(vi.fn(async () => { throw new Error('private server detail'); }));
		form.setField('name', 'Ada');
		form.setField('email', 'ada@example.test');

		expect(await form.submit()).toBe(false);
		expect(form.status).toBe('error');
		expect(form.formError).toBe('Save failed');
	});

	it('clears a field error when the user edits that field', () => {
		const form = createController();
		form.validate();
		expect(form.fieldErrors.name).toBe('Required');
		form.setField('name', 'Ada');
		expect(form.fieldErrors.name).toBeUndefined();
		expect(form.status).toBe('dirty');
	});

	it('resets values, validation, status and dirty state', () => {
		const form = createController();
		form.setField('name', 'Ada');
		form.setField('email', 'ada@example.test');
		expect(form.reset()).toBe(true);
		expect(form.values).toEqual({ name: '', email: '' });
		expect(form.fieldErrors).toEqual({});
		expect(form.status).toBe('idle');
		expect(form.dirty).toBe(false);
	});

	it('does not reset or mutate fields during an in-flight submission', async () => {
		const request = deferred<void>();
		const form = createController(vi.fn(() => request.promise));
		form.setField('name', 'Ada');
		form.setField('email', 'ada@example.test');
		const pending = form.submit();

		expect(form.reset()).toBe(false);
		form.setField('name', 'Grace');
		expect(form.values.name).toBe('Ada');
		request.resolve();
		await pending;
	});
});
