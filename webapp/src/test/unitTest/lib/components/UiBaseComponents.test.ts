import { describe, expect, it } from 'vitest';
import { render } from 'svelte/server';
import UiCheckbox from '../../../../lib/components/UiCheckbox.svelte';
import UiLoader from '../../../../lib/components/UiLoader.svelte';

describe('shared base components', () => {
  it('generates an SSR-safe checkbox id and associates it with its label', () => {
    const { body } = render(UiCheckbox, { props: { label: 'Attivo' } });
    const inputId = body.match(/<input[^>]*id="([^"]+)"/)?.[1];

    expect(inputId).toBeTruthy();
    expect(body).toContain(`for="${inputId}"`);
    expect(body).toContain('Attivo');
  });

  it('preserves an explicitly supplied checkbox id', () => {
    const { body } = render(UiCheckbox, { props: { id: 'warehouse-active', label: 'Attivo' } });

    expect(body).toContain('id="warehouse-active"');
    expect(body).toContain('for="warehouse-active"');
  });

  it('uses a generated loader id consistently for SVG gradient references', () => {
    const { body } = render(UiLoader, { props: { compact: true } });
    const chipId = body.match(/id="([^"]+-chip)"/)?.[1];

    expect(chipId).toBeTruthy();
    expect(body).toContain(`url(#${chipId})`);
  });
});
