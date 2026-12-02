import { expect, test, type Page } from '@playwright/test';

const authTimeout = 15_000;
const warehousePicker = '.warehouse .trigger';
const warehouseStorageKey = 'sentry_warehouse_id';

async function login(page: Page, username: string) {
	await page.goto('/login', { waitUntil: 'domcontentloaded' });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
	await page.locator('#login-username').fill(username);
	await page.locator('#login-password').fill('admin');
	const submit = page.getByRole('main').getByRole('button');
	await expect(submit).toHaveCount(1);
	await submit.click();
	await expect(page.locator('.shell')).toBeVisible({ timeout: authTimeout });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
}

async function assignedWarehouseIds(page: Page): Promise<number[]> {
	return page.evaluate(async () => {
		const response = await fetch('/api/auth/me', {
			credentials: 'include',
			cache: 'no-store'
		});
		if (!response.ok) throw new Error(`/api/auth/me returned ${response.status}`);
		const me = await response.json();
		return me.warehouse_ids as number[];
	});
}

test.describe('F1.5.2 — contexto de almacén en navegador', () => {
	test('ADMIN valida el catálogo operativo y puede abrir el selector', async ({ page }) => {
		await login(page, 'admin');

		const picker = page.locator(warehousePicker);
		await expect(picker).toBeVisible({ timeout: authTimeout });
		await expect(picker).toBeEnabled();

		// ADMIN may resolve its initial active warehouse to another valid catalog entry.
		// Assert the E2E fixture is available in the operational catalog, not preselected.
		await picker.click();
		const options = page.locator('.warehouse .menu [role="option"]');
		await expect(options.first()).toBeVisible();
		await expect(options.filter({ hasText: 'WH-R2-E2E' })).toHaveCount(1);
	});

	test('USER con receiving y sin grant selector descarta un ID persistido ajeno', async ({ page }) => {
		await page.addInitScript((key) => {
			sessionStorage.setItem(key, '999999');
		}, warehouseStorageKey);

		await login(page, 'r2_user');

		const assignedIds = await assignedWarehouseIds(page);
		expect(assignedIds.length).toBeGreaterThan(0);
		const picker = page.locator(warehousePicker);
		await expect(picker).toBeVisible({ timeout: authTimeout });
		await expect(picker).toBeDisabled();
		await expect(picker).toContainText('WH-R2-E2E');

		const persistedId = await page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey);
		expect(persistedId).toBe(String(assignedIds[0]));
		expect(persistedId).not.toBe('999999');
	});

	test('logout elimina el almacén persistido del contexto autenticado', async ({ page }) => {
		await login(page, 'r2_user');
		await expect(page.locator(warehousePicker)).toBeVisible({ timeout: authTimeout });
		await expect.poll(() =>
			page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey)
		).not.toBeNull();

		await page.locator('.topbar button.icon-btn').last().click();
		await expect(page.locator('#login-username')).toBeVisible({ timeout: authTimeout });
		await expect.poll(() =>
			page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey)
		).toBeNull();
	});
});
