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

test.describe('F1.5.3 — Inventario y contexto global de almacén', () => {
	test('usa el almacén activo compartido y no consulta el catálogo administrativo', async ({ page }) => {
		const adminWarehouseRequests: string[] = [];
		const inventoryRequests: string[] = [];
		page.on('request', (request) => {
			const url = new URL(request.url());
			if (url.pathname === '/api/admin/warehouses') adminWarehouseRequests.push(url.toString());
			if (url.pathname === '/api/admin/inventory') inventoryRequests.push(url.toString());
		});

		await login(page, 'admin');
		await page.goto('/inventory', { waitUntil: 'domcontentloaded' });

		const warehouseFilter = page.locator('.filters select').first();
		await expect(warehouseFilter).toBeVisible({ timeout: authTimeout });
		await expect(warehouseFilter).toBeDisabled();

		const activeId = await page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey);
		expect(activeId).not.toBeNull();
		await expect(warehouseFilter).toHaveValue(activeId!);
		await expect.poll(() => inventoryRequests.some((raw) =>
			new URL(raw).searchParams.get('warehouse_id') === activeId
		)).toBe(true);
		expect(adminWarehouseRequests).toEqual([]);
	});

	test('al cambiar el selector global, Inventario recarga exclusivamente el nuevo almacén', async ({ page }) => {
		const inventoryRequests: string[] = [];
		page.on('request', (request) => {
			const url = new URL(request.url());
			if (url.pathname === '/api/admin/inventory') inventoryRequests.push(url.toString());
		});

		await login(page, 'admin');
		await page.goto('/inventory', { waitUntil: 'domcontentloaded' });
		const picker = page.locator(warehousePicker);
		await expect(picker).toBeVisible({ timeout: authTimeout });
		await expect(page.locator('.filters select').first()).toBeDisabled();

		const currentLabel = await picker.innerText();
		const targetCode = currentLabel.includes('APT-LAB') ? 'WH-R2-E2E' : 'APT-LAB';
		await picker.click();
		const target = page.locator('.warehouse .menu [role="option"]').filter({ hasText: targetCode });
		await expect(target).toHaveCount(1);
		await target.locator('button').click();

		const activeId = await page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey);
		expect(activeId).not.toBeNull();
		await expect(picker).toContainText(targetCode);
		await expect.poll(() => page.locator('.filters select').first().inputValue()).toBe(activeId);
		await expect.poll(() => inventoryRequests.some((raw) =>
			new URL(raw).searchParams.get('warehouse_id') === activeId
		)).toBe(true);
	});
});
