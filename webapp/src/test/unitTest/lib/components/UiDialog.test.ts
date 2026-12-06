import { describe, expect, it, vi } from 'vitest';
import { render } from 'svelte/server';
import UiDialog from '../../../../lib/components/UiDialog.svelte';
import UiConfirmDialog from '../../../../lib/components/UiConfirmDialog.svelte';

const i18n = { t: (value: string) => value };

describe('UiDialog', () => {
	it('renders a labelled native dialog with the existing Abellis surface structure', () => {
		const { body } = render(UiDialog, {
			props: {
				title: 'Edit warehouse',
				description: 'Change warehouse details',
				open: false
			},
			context: new Map([['i18n', i18n]])
		});

		expect(body).toContain('<dialog');
		expect(body).toMatch(/aria-labelledby="[^"]+-title"/);
		expect(body).toMatch(/aria-describedby="[^"]+-description"/);
		expect(body).toContain('id="');
		expect(body).toContain('Change warehouse details');
		expect(body).toContain('ui-dialog__header');
		expect(body).not.toContain('<dialog open');
	});

	it('provides a translated close control', () => {
		const { body } = render(UiDialog, {
			props: { title: 'Details', open: false },
			context: new Map([['i18n', i18n]])
		});

		expect(body).toContain('aria-label="Cerrar diálogo"');
	});
});

describe('UiConfirmDialog', () => {
	it('renders a destructive confirmation with cancel and confirm actions', () => {
		const { body } = render(UiConfirmDialog, {
			props: {
				title: 'Delete warehouse',
				message: 'This action cannot be undone.',
				open: false,
				onConfirm: vi.fn()
			},
			context: new Map([['i18n', i18n]])
		});

		expect(body).toContain('Delete warehouse');
		expect(body).toContain('This action cannot be undone.');
		expect(body).toContain('Cancelar');
		expect(body).toContain('Confirmar');
		expect(body).toContain('confirm-button--danger');
	});
});
