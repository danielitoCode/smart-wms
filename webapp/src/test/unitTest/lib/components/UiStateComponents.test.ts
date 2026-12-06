import { describe, expect, it } from 'vitest';
import { render } from 'svelte/server';
import UiBanner from '../../../../lib/components/UiBanner.svelte';
import UiStatePanel from '../../../../lib/components/UiStatePanel.svelte';

const i18n = { t: (value: string) => value };

describe('UiStatePanel', () => {
  const states = [
    { kind: 'loading', role: 'status', busy: 'true' },
    { kind: 'skeleton', role: 'status', busy: 'true' },
    { kind: 'empty', role: 'status', busy: 'false' },
    { kind: 'success', role: 'status', busy: 'false' },
    { kind: 'error', role: 'alert', busy: 'false' },
    { kind: 'forbidden', role: 'alert', busy: 'false' },
    { kind: 'not-supported', role: 'alert', busy: 'false' },
    { kind: 'conflict', role: 'alert', busy: 'false' }
  ] as const;

  it.each(states)('exposes the correct live semantics for $kind', ({ kind, role, busy }) => {
    const { body } = render(UiStatePanel, {
      props: { kind, title: 'Estado', message: 'Mensaje' },
      context: new Map([['i18n', i18n]])
    });

    expect(body).toContain(`data-kind="${kind}"`);
    expect(body).toContain(`role="${role}"`);
    expect(body).toContain(`aria-busy="${busy}"`);
    expect(body).toContain('Mensaje');
  });
});

describe('UiBanner', () => {
  it('announces errors assertively', () => {
    const { body } = render(UiBanner, { props: { tone: 'error', message: 'Error de guardado' } });

    expect(body).toContain('role="alert"');
    expect(body).toContain('aria-live="assertive"');
  });

  it('announces non-error feedback politely', () => {
    const { body } = render(UiBanner, { props: { tone: 'success', message: 'Guardado' } });

    expect(body).toContain('role="status"');
    expect(body).toContain('aria-live="polite"');
  });
});
