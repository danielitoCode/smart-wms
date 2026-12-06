import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';

const css = readFileSync(join(process.cwd(), 'src/styles/tokens.css'), 'utf8');

function declarations(block: string): Record<string, string> {
	return Object.fromEntries(
		[...block.matchAll(/(--[\w-]+):\s*(#[0-9a-fA-F]{6})\s*;/g)].map((match) => [match[1], match[2]])
	);
}

function contrastRatio(foreground: string, background: string): number {
	const luminance = (hex: string) => {
		const channels = [1, 3, 5].map((index) => parseInt(hex.slice(index, index + 2), 16) / 255);
		const linear = channels.map((channel) =>
			channel <= 0.04045 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4
		);
		return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2];
	};
	const values = [luminance(foreground), luminance(background)].sort((a, b) => b - a);
	return (values[0] + 0.05) / (values[1] + 0.05);
}

function expectTextContrast(foreground: string, background: string, label: string) {
	expect(
		contrastRatio(foreground, background),
		`${label} must meet WCAG AA 4.5:1 for normal text`
	).toBeGreaterThanOrEqual(4.5);
}

function expectFocusContrast(foreground: string, background: string, label: string) {
	expect(
		contrastRatio(foreground, background),
		`${label} must meet the 3:1 focus-indicator contrast target`
	).toBeGreaterThanOrEqual(3);
}

describe('F1.11 semantic theme contrast', () => {
	const lightBlock = css.split('@media (prefers-color-scheme: dark)')[0];
	const light = declarations(lightBlock);
	const darkMatch = css.match(/:root\[data-theme='dark'\]\s*\{([\s\S]*?)\n\}/);
	const dark = declarations(darkMatch?.[1] ?? '');

	it('keeps light theme muted and warning text readable', () => {
		for (const surface of ['#ffffff', light['--surface-2'], light['--bg'], light['--surface-subtle'], light['--surface-3']]) {
			expectTextContrast(light['--muted'], surface, `Light muted text on ${surface}`);
		}
		expectTextContrast(light['--warning'], light['--warning-bg'], 'Light warning text on warning surface');
	});

\tit('keeps keyboard focus indicators distinct from theme surfaces', () => {
		for (const surface of ['#ffffff', light['--surface-2'], light['--bg'], light['--surface-subtle'], light['--surface-3']]) {
			expectFocusContrast(light['--focus-outline'], surface, `Light focus outline on ${surface}`);
		}
		for (const surface of [dark['--surface'], dark['--surface-2'], dark['--surface-3']]) {
			expectFocusContrast(dark['--focus-outline'], surface, `Dark focus outline on ${surface}`);
		}
	});

	it('keeps dark theme muted and warning text readable', () => {
		expectTextContrast(dark['--muted'], dark['--surface'], 'Dark muted text on surface');
		expectTextContrast(dark['--warning'], dark['--warning-bg'], 'Dark warning text on warning surface');
	});
});
