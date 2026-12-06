import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';

const appCss = readFileSync(join(process.cwd(), 'src/styles/app.css'), 'utf8');
const tokensCss = readFileSync(join(process.cwd(), 'src/styles/tokens.css'), 'utf8');
const shell = readFileSync(join(process.cwd(), 'src/routes/(app)/+layout.svelte'), 'utf8');
const dialog = readFileSync(join(process.cwd(), 'src/lib/components/UiDialog.svelte'), 'utf8');
const toastCard = readFileSync(join(process.cwd(), 'src/lib/components/toast/ToastCard.svelte'), 'utf8');
const statePanel = readFileSync(join(process.cwd(), 'src/lib/components/UiStatePanel.svelte'), 'utf8');

describe('F1.11 keyboard and motion preferences', () => {
	it('provides a global visible focus indicator for keyboard-operable controls', () => {
		expect(appCss).toMatch(/:focus-visible\s*\{[\s\S]*?outline:\s*3px solid var\(--focus-outline/);
		expect(appCss).toMatch(/outline-offset:\s*2px/);
		expect(tokensCss).toContain('--focus-outline: #004c8b');
		expect(tokensCss).toMatch(/:root\[data-theme='dark'\][\s\S]*?--focus-outline: #e9a50b/);
	});

	it('avoids smooth scrolling and view transitions when reduced motion is requested', () => {
		expect(shell).toMatch(/function prefersReducedMotion\(\)/);
		expect(shell).toMatch(/prefersReducedMotion\(\) \|\| typeof document === 'undefined' \|\| !document\.startViewTransition/);
		expect(shell).toMatch(/behavior: prefersReducedMotion\(\) \? 'auto' : 'smooth'/);
		expect(shell).toMatch(/@media \(prefers-reduced-motion: reduce\)[\s\S]*?\.shell,[\s\S]*?\.sidebar,[\s\S]*?\.brand-text,[\s\S]*?transition: none !important/);
	});

	it('keeps the mobile navigation out of the tab order while closed and traps focus while open', () => {
		expect(shell).toMatch(/id="app-sidebar"[\s\S]*?role=\{mobileViewport && sidebarOpen \? 'dialog' : undefined\}/);
		expect(shell).toMatch(/inert=\{mobileViewport && !sidebarOpen\}/);
		expect(shell).toMatch(/aria-controls="app-sidebar"[\s\S]*?aria-expanded=\{mobileViewport && sidebarOpen\}/);
		expect(shell).toMatch(/function handleMobileSidebarKeydown\(event: KeyboardEvent\)/);
		expect(shell).toMatch(/event\.key === 'Escape'[\s\S]*?menuButtonEl\?\.focus\(\)/);
		expect(shell).toMatch(/event\.shiftKey[\s\S]*?last\.focus\(\)/);
		expect(shell).toMatch(/!event\.shiftKey[\s\S]*?first\.focus\(\)/);
		expect(shell).toMatch(/title=\{item\.label\}[\s\S]*?aria-label=\{navCollapsed \? item\.label : undefined\}/);
	});

	it('disables toast animation and transitions for reduced motion', () => {
		expect(toastCard).toMatch(/@media \(prefers-reduced-motion: reduce\)[\s\S]*?\.tc-action[\s\S]*?\.tc-close[\s\S]*?transition: none !important/);
	});

	it('announces state panels with polite or assertive live semantics', () => {
		expect(statePanel).toMatch(/busy \|\| kind === 'empty' \|\| kind === 'success' \? 'status' : 'alert'/);
		expect(statePanel).toMatch(/aria-busy=\{busy\} aria-live=\{live\}/);
	});

	it('moves initial dialog focus to its heading without autofocus', () => {
		expect(dialog).toMatch(/element\.showModal\(\)[\s\S]*?querySelector<HTMLElement>\('\.ui-dialog__heading h2'\)\?\.focus\(\)/);
		expect(dialog).not.toContain('autofocus');
	});

	it('uses a named navigation landmark', () => {
		expect(shell).toContain('<nav class="main-nav" aria-label={i18n.t(\'Navegación principal\')}>');
	});
});
