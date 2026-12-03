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

async function switchWarehouse(page: Page, targetCode: string) {
	const picker = page.locator(warehousePicker);
	await picker.click();
	const target = page.locator('.warehouse .menu [role="option"]').filter({ hasText: targetCode });
	await expect(target).toHaveCount(1);
	await target.locator('button').click();
	await expect(picker).toContainText(targetCode);
	return page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey);
}

test.describe('F1.5.4 — Cycle Count y Putaway con contexto compartido', () => {
	test('Cycle Count refleja el almacén global y no ofrece un override local', async ({ page }) => {
		await login(page, 'admin');
		await page.goto('/cycle-count', { waitUntil: 'domcontentloaded' });
		const picker = page.locator(warehousePicker);
		await expect(picker).toBeVisible({ timeout: authTimeout });
		const activeId = await page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey);
		expect(activeId).not.toBeNull();
		await expect(page.locator('.warehouse-context')).toContainText(activeId!);
		await expect(page.getByLabel('ID de almacén')).toHaveCount(0);
		const targetCode = (await picker.innerText()).includes('APT-LAB') ? 'WH-R2-E2E' : 'APT-LAB';
		const changedId = await switchWarehouse(page, targetCode);
		expect(changedId).not.toBe(activeId);
		await expect(page.locator('.warehouse-context')).toContainText(changedId!);
	});

	test('Putaway consulta y refresca únicamente el almacén global activo', async ({ page }) => {
		const requests: string[] = [];
		page.on('request', request => {
			const url = new URL(request.url());
			if (/^\/api\/putaway\/(pending|staging-summary)\//.test(url.pathname)) requests.push(url.pathname);
		});
		await login(page, 'admin');
		await page.goto('/putaway', { waitUntil: 'domcontentloaded' });
		const picker = page.locator(warehousePicker);
		await expect(picker).toBeVisible({ timeout: authTimeout });
		const firstId = await page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey);
		expect(firstId).not.toBeNull();
		await expect.poll(() => requests.some(path => path.endsWith('/' + firstId))).toBe(true);
		await expect(page.getByLabel('ID de almacén')).toHaveCount(0);

		const requestStart = requests.length;
		const targetCode = (await picker.innerText()).includes('APT-LAB') ? 'WH-R2-E2E' : 'APT-LAB';
		const secondId = await switchWarehouse(page, targetCode);
		expect(secondId).not.toBe(firstId);
		await expect.poll(() => requests.slice(requestStart).some(path => path.endsWith('/' + secondId))).toBe(true);
		expect(requests.slice(requestStart).every(path => path.endsWith('/' + secondId))).toBe(true);
	});
	test('Cycle Count envía el almacén global y muestra la denegación sin simular creación', async ({ page }) => {
		await login(page, 'admin');
		let submittedWarehouseId: number | undefined;
		await page.route('**/api/inventory/cycle-count/create', async route => {
			if (route.request().method() === 'POST') {
				submittedWarehouseId = route.request().postDataJSON()?.warehouse_id;
				await route.fulfill({ status: 403, contentType: 'application/json', body: JSON.stringify({ error: 'Forbidden' }) });
				return;
			}
			await route.continue();
		});
		await page.goto('/cycle-count', { waitUntil: 'domcontentloaded' });
		await expect(page.locator('.warehouse-context')).toBeVisible({ timeout: authTimeout });
		await page.locator('form.panel input[type="text"]').fill('3');
		const activeId = await page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey);
		await page.locator('form.panel button[type="submit"]').click();
		await expect(page.getByRole('alert')).toBeVisible();
		expect(submittedWarehouseId).toBe(Number(activeId));
		await expect(page.locator('.created li')).toHaveCount(0);
	});

	test('Putaway muestra la denegación del servidor y no habilita acciones de tarea', async ({ page }) => {
		await login(page, 'admin');
		await page.route('**/api/putaway/pending/*', route =>
			route.fulfill({ status: 403, contentType: 'application/json', body: JSON.stringify({ error: 'Forbidden' }) })
		);
		await page.route('**/api/putaway/staging-summary/*', route =>
			route.fulfill({ status: 403, contentType: 'application/json', body: JSON.stringify({ error: 'Forbidden' }) })
		);
		await page.goto('/putaway', { waitUntil: 'domcontentloaded' });
		await expect(page.getByRole('alert')).toBeVisible({ timeout: authTimeout });
		await expect(page.getByRole('button', { name: /Confirmar putaway|Conferma putaway|Confirm putaway/i })).toHaveCount(0);
	});

});
