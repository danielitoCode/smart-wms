import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';

const appCss = readFileSync(join(process.cwd(), 'src/styles/app.css'), 'utf8');
const tokensCss = readFileSync(join(process.cwd(), 'src/styles/tokens.css'), 'utf8');
const shell = readFileSync(join(process.cwd(), 'src/routes/(app)/+layout.svelte'), 'utf8');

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
});
