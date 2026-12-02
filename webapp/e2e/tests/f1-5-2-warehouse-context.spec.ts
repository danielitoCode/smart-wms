import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { expect, test, type Page } from '@playwright/test';

const authTimeout = 15_000;
const warehousePicker = '.warehouse .trigger';
const warehouseStorageKey = 'sentry_warehouse_id';
const composeFile = fileURLToPath(new URL('../../../docker-compose.r2-e2e.yml', import.meta.url));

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

/** Mutates only the dedicated smart-wms-r2-e2e PostgreSQL container. */
function setReceivingUserAssignment(assigned: boolean): void {
	const assignment = assigned
		? 'ARRAY[warehouse_id]'
		: "'{}'::integer[]";
	const sql = `UPDATE users SET warehouse_ids = ${assignment} WHERE username = 'r2_user';`;
	execFileSync('docker', [
		'compose', '-f', composeFile, '-p', 'smart-wms-r2-e2e',
		'exec', '-T', 'db', 'psql', '-v', 'ON_ERROR_STOP=1',
		'-U', 'sentry', '-d', 'sentry_test', '-c', sql
	], { stdio: 'pipe' });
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

	test('revocación de asignación durante la sesión invalida el almacén activo', async ({ page }) => {
		await login(page, 'r2_user');
		const picker = page.locator(warehousePicker);
		await expect(picker).toBeVisible({ timeout: authTimeout });
		expect(await assignedWarehouseIds(page)).toHaveLength(1);

		// Ensure the next navigation changes pathname and forces a fresh /me validation.
		await page.goto('/dashboard', { waitUntil: 'domcontentloaded' });
		try {
			setReceivingUserAssignment(false);
			await page.goto('/receiving', { waitUntil: 'domcontentloaded' });

			await expect(page.getByText('No tienes almacenes activos asignados.')).toBeVisible({
				timeout: authTimeout
			});
			// With no active/assigned warehouse the application removes the picker entirely.
			await expect(picker).toHaveCount(0);
			await expect.poll(() => assignedWarehouseIds(page)).toEqual([]);
			await expect.poll(() =>
				page.evaluate((key) => sessionStorage.getItem(key), warehouseStorageKey)
			).toBeNull();
		} finally {
			// Restore the fixture even when an assertion fails, so later E2E specs stay isolated.
			setReceivingUserAssignment(true);
		}
	});

	test('cambiar almacén aborta una petición pendiente de la generación anterior', async ({ page }) => {
		await login(page, 'admin');
		const picker = page.locator(warehousePicker);
		await expect(picker).toBeVisible({ timeout: authTimeout });
		await expect(picker).toBeEnabled();

		let releaseRoute: (() => void) | undefined;
		let routeReached!: () => void;
		const pendingRouteReached = new Promise<void>((resolve) => {
			routeReached = resolve;
		});
		const routeHold = new Promise<void>((resolve) => {
			releaseRoute = resolve;
		});

		const pendingRouteMatcher = (url: URL) =>
			url.pathname === '/api/auth/me' && url.searchParams.get('f1_5_2_pending') === '1';
		await page.route(pendingRouteMatcher, async (route) => {
			routeReached();
			await routeHold;
			try {
				await route.fulfill({ status: 200, contentType: 'application/json', body: '{}' });
			} catch (error) {
				// AbortController may already have completed the route while this handler was held.
				if (!String(error).includes('Route is already handled')) throw error;
			}
		});

		try {
			await page.evaluate(async () => {
				const [scope, api] = await Promise.all([
					import('/src/core/infrastructure/warehouse/WarehouseRequestScope.ts'),
					import('/src/core/infrastructure/api/ApiClient.ts')
				]);
				const request = scope.beginWarehouseScopedRequest();
				const outcome = api.apiClient.get('/api/auth/me?f1_5_2_pending=1', {
					signal: request.signal
				}).then(
					() => 'resolved',
					(error: { code?: string; name?: string }) => error.code ?? error.name ?? 'unknown'
				);
				(window as any).__f1_5_2_pending = { request, outcome };
			});
			await pendingRouteReached;

			const currentLabel = await picker.innerText();
			const targetCode = currentLabel.includes('APT-LAB') ? 'WH-R2-E2E' : 'APT-LAB';
			await picker.click();
			const target = page.locator('.warehouse .menu [role="option"]').filter({ hasText: targetCode });
			await expect(target).toHaveCount(1);
			await target.locator('button').click();

			await expect.poll(() =>
				page.evaluate(async () => (window as any).__f1_5_2_pending.outcome)
			).toBe('cancelled');
			const requestState = await page.evaluate(() => ({
				aborted: (window as any).__f1_5_2_pending.request.signal.aborted,
				current: (window as any).__f1_5_2_pending.request.isCurrent()
			}));
			expect(requestState).toEqual({ aborted: true, current: false });
		} finally {
			releaseRoute?.();
			await page.unroute(pendingRouteMatcher);
		}
	});
});
