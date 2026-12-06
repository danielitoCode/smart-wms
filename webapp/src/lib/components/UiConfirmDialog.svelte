<script lang="ts">
	import { getContext } from 'svelte';
	import type { I18nState } from '../i18n/i18n.svelte';
	import UiDialog from './UiDialog.svelte';

	type Props = {
		open?: boolean;
		title: string;
		message: string;
		confirmLabel?: string;
		cancelLabel?: string;
		workingLabel?: string;
		errorLabel?: string;
		confirmTone?: 'danger' | 'primary';
		onConfirm: () => void | Promise<void>;
		onCancel?: () => void;
	};

	let {
		open = $bindable(false),
		title,
		message,
		confirmLabel,
		cancelLabel,
		workingLabel,
		errorLabel,
		confirmTone = 'danger',
		onConfirm,
		onCancel
	}: Props = $props();

	let busy = $state(false);
	let failed = $state(false);
	const i18n = getContext<I18nState | undefined>('i18n');
	const labels = $derived({
		confirm: confirmLabel ?? i18n?.t('Confirmar') ?? 'Confirmar',
		cancel: cancelLabel ?? i18n?.t('Cancelar') ?? 'Cancelar',
		working: workingLabel ?? i18n?.t('Procesando…') ?? 'Procesando…',
		error: errorLabel ?? i18n?.t('No se pudo completar la operación. Inténtalo de nuevo.') ?? 'No se pudo completar la operación. Inténtalo de nuevo.'
	});

	$effect(() => {
		if (open) failed = false;
	});

	async function confirm() {
		if (busy || !open) return;
		busy = true;
		failed = false;
		try {
			await onConfirm();
			open = false;
		} catch {
			failed = true;
		} finally {
			busy = false;
		}
	}

	function cancel() {
		if (busy) return;
		open = false;
		onCancel?.();
	}
</script>

<UiDialog bind:open {title} busy={busy} closeOnBackdrop={!busy} closeOnEscape={!busy}>
	<p class="confirm-message">{message}</p>
	{#if failed}
		<p class="confirm-error" role="alert">{labels.error}</p>
	{/if}
	{#snippet footer()}
		<button type="button" class="confirm-button confirm-button--secondary" disabled={busy} onclick={cancel}>
			{labels.cancel}
		</button>
		<button
			type="button"
			class="confirm-button"
			class:confirm-button--danger={confirmTone === 'danger'}
			class:confirm-button--primary={confirmTone === 'primary'}
			disabled={busy}
			aria-busy={busy}
			onclick={confirm}
		>
			{busy ? labels.working : labels.confirm}
		</button>
	{/snippet}
</UiDialog>

<style>
	.confirm-message {
		margin: 0;
		color: var(--ink, #132234);
		font: 400 0.9rem/1.55 var(--body, Inter, system-ui, sans-serif);
		white-space: pre-wrap;
	}
	.confirm-error {
		margin: 0.8rem 0 0;
		padding: 0.65rem 0.75rem;
		border: 1px solid color-mix(in srgb, var(--danger, #b3322b) 30%, var(--line, #d9e2ec));
		border-radius: 8px;
		background: var(--danger-bg, #fdf0ef);
		color: var(--danger, #b3322b);
		font: 500 0.82rem/1.45 var(--body, Inter, system-ui, sans-serif);
	}
	.confirm-button {
		min-height: 2.35rem;
		padding: 0.5rem 0.9rem;
		border: 1px solid transparent;
		border-radius: var(--radius-field, 8px);
		font: 650 0.84rem var(--body, Inter, system-ui, sans-serif);
		cursor: pointer;
	}
	.confirm-button--secondary {
		border-color: var(--line, #d9e2ec);
		background: var(--surface-2, #eef2f6);
		color: var(--ink, #132234);
	}
	.confirm-button--danger { background: var(--danger, #b3322b); color: #fff; }
	.confirm-button--primary { background: var(--navy, #004c8b); color: #fff; }
	.confirm-button:focus-visible { outline: 3px solid var(--focus, var(--lightblue, #8fb4da)); outline-offset: 2px; }
	.confirm-button:disabled { cursor: not-allowed; opacity: 0.6; }
</style>
