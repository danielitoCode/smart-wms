import { describe, expect, it, vi } from 'vitest';
import { render } from 'svelte/server';
import LocaleSwitcher from '../../../../lib/components/LocaleSwitcher.svelte';

describe('LocaleSwitcher accessibility', () => {
	it('exposes the current locale in the trigger name and controls relationship', () => {
		const i18n = {
			locale: 'it',
			t: (value: string) => value,
			setLocale: vi.fn()
		};
		const { body } = render(LocaleSwitcher, {
			context: new Map([['i18n', i18n]])
		});

		expect(body).toContain('aria-label="Idioma: Italiano"');
		expect(body).toContain('aria-expanded="false"');
		expect(body).toContain('aria-controls="locale-menu"');
		expect(body).toContain('id="locale-menu"');
		expect(body).toContain('role="group"');
		expect(body).toContain('hidden');
		expect(body.match(/alt=""/g)).toHaveLength(4);
		expect(body).not.toContain('role="listbox"');
		expect(body).not.toContain('role="option"');
	});

	it('keeps the language trigger as a native keyboard-operable button', () => {
		const i18n = {
			locale: 'en',
			t: (value: string) => value,
			setLocale: vi.fn()
		};
		const { body } = render(LocaleSwitcher, {
			context: new Map([['i18n', i18n]])
		});

		expect(body).toContain('<button');
		expect(body).toContain('aria-label="Idioma: English"');
	});
});
