<script lang="ts">
	import { getContext, type Snippet } from 'svelte';
	import type { I18nState } from '../i18n/i18n.svelte';

	type Props = {
		open?: boolean;
		title: string;
		description?: string;
		closeLabel?: string;
		closeOnBackdrop?: boolean;
		closeOnEscape?: boolean;
		busy?: boolean;
		size?: 'sm' | 'md' | 'lg';
		onOpenChange?: (open: boolean) => void;
		children?: Snippet;
		footer?: Snippet;
	};

	let {
		open = $bindable(false),
		title,
		description,
		closeLabel,
		closeOnBackdrop = true,
		closeOnEscape = true,
		busy = false,
		size = 'md',
		onOpenChange,
		children,
		footer
	}: Props = $props();

	const dialogId = $props.id();
	let dialogEl = $state<HTMLDialogElement | null>(null);
	let previousFocus = $state<HTMLElement | null>(null);
	const i18n = getContext<I18nState | undefined>('i18n');
	const resolvedCloseLabel = $derived(closeLabel ?? i18n?.t('Cerrar diálogo') ?? 'Cerrar diálogo');

	function setOpen(next: boolean) {
		if (open === next) return;
		open = next;
		onOpenChange?.(next);
	}

	function handleCancel(event: Event) {
		if (busy || !closeOnEscape) {
			event.preventDefault();
			return;
		}
	}

	function handleClose() {
		if (open) setOpen(false);
		const target = previousFocus;
		previousFocus = null;
		if (target?.isConnected) target.focus();
	}

	function handleBackdropClick(event: MouseEvent) {
		if (!closeOnBackdrop || busy || event.target !== dialogEl) return;
		dialogEl?.close();
	}

	$effect(() => {
		const element = dialogEl;
		if (!element) return;
		if (open && !element.open) {
			previousFocus = document.activeElement instanceof HTMLElement
				? document.activeElement
				: null;
			element.showModal();
			// Move focus to the dialog heading so assistive technology announces its context.
			element.querySelector<HTMLElement>('.ui-dialog__heading h2')?.focus();
		} else if (!open && element.open) {
			element.close();
		}
	});
</script>

<dialog
	bind:this={dialogEl}
	class="ui-dialog"
	class:ui-dialog--sm={size === 'sm'}
	class:ui-dialog--lg={size === 'lg'}
	aria-labelledby={`${dialogId}-title`}
	aria-describedby={description ? `${dialogId}-description` : undefined}
	aria-modal="true"
	oncancel={handleCancel}
	onclose={handleClose}
	onclick={handleBackdropClick}
>
	<section class="ui-dialog__surface" aria-busy={busy}>
		<header class="ui-dialog__header">
			<div class="ui-dialog__heading">
				<h2 id={`${dialogId}-title`} tabindex="-1">{title}</h2>
				{#if description}<p id={`${dialogId}-description`}>{description}</p>{/if}
			</div>
			<button
				type="button"
				class="ui-dialog__close"
				aria-label={resolvedCloseLabel}
				disabled={busy}
				onclick={() => dialogEl?.close()}
			>
				<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
					<path d="M18 6 6 18M6 6l12 12" stroke-linecap="round" />
				</svg>
			</button>
		</header>
		{#if children}
			<div class="ui-dialog__body">
				{@render children()}
			</div>
		{/if}
		{#if footer}
			<footer class="ui-dialog__footer">
				{@render footer()}
			</footer>
		{/if}
	</section>
</dialog>

<style>
	.ui-dialog {
		width: min(34rem, calc(100vw - 2rem));
		max-width: calc(100vw - 2rem);
		max-height: min(85dvh, 48rem);
		padding: 0;
		overflow: auto;
		border: 1px solid color-mix(in srgb, var(--line, #d9e2ec) 90%, transparent);
		border-radius: 14px;
		background: var(--card, #fff);
		color: var(--ink, #132234);
		box-shadow: 0 18px 40px rgba(15, 23, 42, 0.16), 0 0 0 1px color-mix(in srgb, #fff 40%, transparent) inset;
	}
	.ui-dialog--sm { width: min(26rem, calc(100vw - 2rem)); }
	.ui-dialog--lg { width: min(48rem, calc(100vw - 2rem)); }
	.ui-dialog::backdrop {
		background: rgba(9, 24, 40, 0.42);
		backdrop-filter: blur(2px);
	}
	.ui-dialog[open] { animation: ui-dialog-in 0.22s cubic-bezier(0.22, 1, 0.36, 1) both; }
	.ui-dialog__surface { min-width: 0; }
	.ui-dialog__header {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 1rem;
		padding: 1rem 1.1rem 0.8rem;
		border-bottom: 1px solid color-mix(in srgb, var(--line, #d9e2ec) 70%, transparent);
	}
	.ui-dialog__heading { min-width: 0; }
	.ui-dialog h2 {
		margin: 0;
		color: var(--head-ink, #012a50);
		font: 700 0.95rem/1.35 var(--disp, 'Space Grotesk', system-ui, sans-serif);
	}
	.ui-dialog__heading p {
		margin: 0.35rem 0 0;
		color: var(--slate, #5c6b7d);
		font: 400 0.84rem/1.5 var(--body, Inter, system-ui, sans-serif);
	}
	.ui-dialog__close {
		display: grid;
		flex: 0 0 auto;
		width: 2rem;
		height: 2rem;
		place-items: center;
		border: 1px solid transparent;
		border-radius: 8px;
		background: transparent;
		color: var(--slate, #5c6b7d);
		cursor: pointer;
	}
	.ui-dialog__close:hover:not(:disabled) {
		border-color: var(--line, #d9e2ec);
		background: color-mix(in srgb, var(--navy, #004c8b) 7%, transparent);
		color: var(--navy, #004c8b);
	}
	.ui-dialog__body { padding: 1rem 1.1rem; }
	.ui-dialog__footer {
		display: flex;
		justify-content: flex-end;
		flex-wrap: wrap;
		gap: 0.55rem;
		padding: 0.8rem 1.1rem 1rem;
		border-top: 1px solid color-mix(in srgb, var(--line, #d9e2ec) 70%, transparent);
	}
	.ui-dialog button:focus-visible {
		outline: 3px solid var(--focus, var(--lightblue, #8fb4da));
		outline-offset: 2px;
	}
	.ui-dialog button:disabled { cursor: not-allowed; opacity: 0.6; }
	@keyframes ui-dialog-in {
		from { opacity: 0; transform: translateY(8px) scale(0.98); }
		to { opacity: 1; transform: translateY(0) scale(1); }
	}
	@media (prefers-reduced-motion: reduce) {
		.ui-dialog[open] { animation: none; }
	}
</style>
