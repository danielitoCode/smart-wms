import { execFileSync } from 'node:child_process';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { expect, test, type Locator, type Page, type Route } from '@playwright/test';

const repoRoot = resolve(fileURLToPath(new URL('../../..', import.meta.url)));

const ORDER_ID = 94001;
const LINE_ID = 94002;

async function login(page: Page, username: string) {
	// Temporary startup diagnostics: capture failures before the app leaves its boot screen.
	page.on('pageerror', (error) => {
		console.error('[E2E pageerror]', error);
	});
	page.on('console', (message) => {
		if (message.type() === 'error') {
			console.error('[E2E console]', message.text());
		}
	});
	page.on('requestfailed', (request) => {
		console.error('[E2E requestfailed]', request.method(), request.url(), request.failure()?.errorText);
	});
	page.on('response', (response) => {
		if (response.status() >= 400) {
			console.error('[E2E HTTP]', response.status(), response.request().method(), response.url());
		}
	});
	await page.goto('/login', { waitUntil: 'domcontentloaded' });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready', { timeout: 15_000 });
	await page.locator('#login-username').fill(username);
	await page.locator('#login-password').fill('admin');
	const submit = page.getByRole('main').getByRole('button');
	await expect(submit).toHaveCount(1);
	await submit.click();
	await expect(page.locator('.shell')).toBeVisible({ timeout: 20_000 });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready', { timeout: 15_000 });
}

function orderProjection(status: 'OPEN' | 'PICKED') {
	return {
		so_id: ORDER_ID,
		so_number: `SO-F1-4-${status}`,
		so_barcode: null,
		customer_name: 'F1.4 E2E customer',
		customer_phone: null,
		customer_email: 'f14@example.test',
		customer_address: null,
		status,
		priority: 0,
		warehouse_id: 1,
		ship_method: null,
		ship_address: null,
		order_date: '2026-12-01T10:00:00Z',
		ship_by_date: null,
		created_at: '2026-12-01T10:00:00Z',
		created_by: 'e2e',
		picked_at: status === 'PICKED' ? '2026-12-01T10:30:00Z' : null,
		packed_at: null,
		shipped_at: null,
		shipped_date_local: null,
		order_total: '20.00',
		customer_shipping_paid: null,
		memo: 'F1.4 authorization fixture',
		source_system: null,
		order_origin: null,
		carrier: null,
		tracking_number: null,
		order_type: 'sale',
		parent_so_id: null,
		parent_so_number: null,
		backorder_opened_at: null,
		backorder_fulfillable_at: null,
		cancellation_reason: null,
		printed_at: null,
		billing_address_name: null,
		billing_address_line1: null,
		billing_address_line2: null,
		billing_address_city: null,
		billing_address_state: null,
		billing_address_postal_code: null,
		billing_address_country: null,
		billing_address_phone: null,
		shipping_address_name: null,
		shipping_address_line1: null,
		shipping_address_line2: null,
		shipping_address_city: null,
		shipping_address_state: null,
		shipping_address_postal_code: null,
		shipping_address_country: null,
		shipping_address_phone: null
	};
}

function orderLine(status: 'OPEN' | 'PICKED') {
	return {
		so_line_id: LINE_ID,
		line_number: 1,
		item_id: 94003,
		sku: 'F14-E2E-SKU',
		item_name: 'F1.4 authorization item',
		upc: null,
		quantity_ordered: 2,
		quantity_allocated: status === 'PICKED' ? 2 : 0,
		quantity_picked: status === 'PICKED' ? 1 : 0,
		quantity_packed: 0,
		quantity_shipped: 0,
		quantity_received: 0,
		status
	};
}

async function mockSalesOrderApi(page: Page, status: 'OPEN' | 'PICKED') {
	let updateRequests = 0;
	let salesOrderReads = 0;

	await page.route('**/api/admin/source-systems', async (route) => {
		await route.fulfill({ json: { source_systems: [] } });
	});
	await page.route('**/api/admin/sales-orders**', async (route: Route) => {
		const request = route.request();
		const url = new URL(request.url());
		const path = url.pathname;
		if (request.method() === 'GET' && path.endsWith('/related')) {
			await route.fulfill({ json: { so_id: ORDER_ID, related_count: 0, records: [] } });
			return;
		}
		if (request.method() === 'GET' && path.endsWith('/source-systems')) {
			await route.fulfill({ json: { source_systems: [] } });
			return;
		}
		if (request.method() === 'GET' && path === '/api/admin/sales-orders') {
			salesOrderReads += 1;
			await route.fulfill({
				json: {
					sales_orders: [{
						...orderProjection(status),
						lines: undefined,
						line_count: 1
					}],
					total: 1,
					page: 1,
					per_page: 50,
					pages: 1
				}
			});
			return;
		}
		if (request.method() === 'GET' && path === `/api/admin/sales-orders/${ORDER_ID}`) {
			salesOrderReads += 1;
			await route.fulfill({
				json: {
					sales_order: orderProjection(status),
					lines: [orderLine(status)],
					pick_tasks: status === 'PICKED' ? [{
						pick_task_id: 94004,
						so_line_id: LINE_ID,
						item_id: 94003,
						sku: 'F14-E2E-SKU',
						item_name: 'F1.4 authorization item',
						bin_id: 94005,
						bin_code: 'F14-BIN',
						quantity_picked: 1,
						picked_at: '2026-12-01T10:30:00Z',
						picked_by: 'e2e',
						status: 'PICKED'
					}] : []
				}
			});
			return;
		}
		if (request.method() === 'PUT' && path === `/api/admin/sales-orders/${ORDER_ID}`) {
			updateRequests += 1;
			await route.fulfill({ status: 200, json: { message: 'updated' } });
			return;
		}
		await route.continue();
	});

	return {
		updateCount: () => updateRequests,
		readCount: () => salesOrderReads
	};
}


async function setFullEditGrant(enabled: boolean) {
	const composeFile = resolve(repoRoot, 'docker-compose.r2-e2e.yml');
	const statement = enabled
		? "INSERT INTO user_page_permissions (user_id, page_key) SELECT user_id, 'so-full-edit' FROM users WHERE username = 'r2_so_full_edit' ON CONFLICT DO NOTHING;"
		: "DELETE FROM user_page_permissions WHERE user_id = (SELECT user_id FROM users WHERE username = 'r2_so_full_edit') AND page_key = 'so-full-edit';";
	execFileSync('docker', [
		'compose', '-f', composeFile, '-p', 'smart-wms-r2-e2e',
		'exec', '-T', 'db', 'psql', '-v', 'ON_ERROR_STOP=1',
		'-U', 'sentry', '-d', 'sentry_test', '-c', statement
	], { cwd: repoRoot, stdio: 'pipe', timeout: 15_000 });
}

async function openOrder(page: Page, status: 'OPEN' | 'PICKED') {
	const currentPath = new URL(page.url()).pathname;
	if (currentPath === '/management/sales-orders') {
		await page.reload({ waitUntil: 'domcontentloaded' });
	} else {
		// Always enter through the canonical route; /sales-orders is only a legacy alias.
		await page.goto('/management/sales-orders', { waitUntil: 'domcontentloaded' });
	}
	await expect(page.getByRole('button', { name: `SO-F1-4-${status}` })).toBeVisible();
	await page.getByRole('button', { name: `SO-F1-4-${status}` }).click();
	const dialog = page.getByRole('dialog');
	await expect(dialog).toBeVisible();
	await expect(dialog.getByRole('heading', { name: `SO-F1-4-${status}` })).toBeVisible();
	return dialog;
}

async function attemptHeaderUpdate(dialog: Locator, fillCustomer = true) {
	await dialog.getByRole('button', { name: /Modifica|Editar|Edit/i }).click();
	const customer = dialog.getByLabel(/Cliente|Customer/i);
	await expect(customer).toBeVisible();
	if (fillCustomer) await customer.fill('Changed by F1.4 E2E');
	return dialog.getByRole('button', { name: /Salva modifiche|Guardar cambios|Save changes/i });
}

test.describe('F1.4-C — override so-full-edit en Sales Orders', () => {
	test('USER con override pero sin sales-orders no accede a la ruta ni carga pedidos', async ({ page }) => {
		await login(page, 'r2_so_override_only');
		let listReads = 0;
		await page.route('**/api/admin/sales-orders**', async (route) => {
			if (route.request().method() === 'GET' && new URL(route.request().url()).pathname === '/api/admin/sales-orders') {
				listReads += 1;
			}
			await route.continue();
		});

		await page.goto('/sales-orders', { waitUntil: 'domcontentloaded' });
		await expect(page.locator('.content')).toContainText(/Accesso negato|Acceso denegado|Access denied/i);
		expect(listReads).toBe(0);
		const serverStatus = await page.evaluate(async () => {
			const response = await fetch('/api/admin/sales-orders', {
				credentials: 'include',
				cache: 'no-store'
			});
			return response.status;
		});
		expect(serverStatus).toBe(403);
	});

	test('USER con solo sales-orders puede editar OPEN pero no modificar PICKED', async ({ page }) => {
		await login(page, 'r2_so_page_only');
		const openApi = await mockSalesOrderApi(page, 'OPEN');
		const openDialog = await openOrder(page, 'OPEN');
		const openSave = await attemptHeaderUpdate(openDialog);
		await expect(openSave).toBeEnabled();
		await openSave.click();
		await expect.poll(openApi.updateCount).toBe(1);

		await openDialog.getByRole('button', { name: /Chiudi|Cerrar|Close/i }).click();
		const pickedApi = await mockSalesOrderApi(page, 'PICKED');
		const pickedDialog = await openOrder(page, 'PICKED');
		const pickedSave = await attemptHeaderUpdate(pickedDialog, false);
		await expect(pickedSave).toBeDisabled();
		await expect(pickedDialog.getByRole('button', { name: /Liberar|Rilascia|Release/i })).toHaveCount(0);
		const pickedLines = pickedDialog.locator('.so-section').filter({ hasText: /Líneas|Linee|Lines|Righe/ });
		await expect(pickedLines.locator('tbody input[type="number"]')).toHaveCount(0);
		expect(pickedApi.updateCount()).toBe(0);
	});

	test('USER con sales-orders + so-full-edit puede modificar pedidos PICKED', async ({ page }) => {
		// Seed the override explicitly so this scenario never depends on residual DB state.
		await setFullEditGrant(true);
		await login(page, 'r2_so_full_edit');
		const api = await mockSalesOrderApi(page, 'PICKED');
		const dialog = await openOrder(page, 'PICKED');
		const save = await attemptHeaderUpdate(dialog);
		await expect(save).toBeEnabled();
		await expect(dialog.getByRole('button', { name: /Liberar|Rilascia|Release/i })).toBeVisible();
		const pickedLines = dialog.locator('.so-section').filter({ hasText: /Líneas|Linee|Lines|Righe/ });
		await expect(pickedLines.locator('tbody input[type="number"]')).toHaveCount(1);
		await save.click();
		await expect.poll(api.updateCount).toBe(1);
	});

	test('revocar so-full-edit y revalidar /me bloquea las modificaciones post-OPEN', async ({ page }) => {
		await setFullEditGrant(true);
		await login(page, 'r2_so_full_edit');
		const api = await mockSalesOrderApi(page, 'PICKED');
		const dialog = await openOrder(page, 'PICKED');
		const initialSave = await attemptHeaderUpdate(dialog);
		await expect(initialSave).toBeEnabled();

		await setFullEditGrant(false);
		const refreshedMe = page.waitForResponse((response) =>
			response.url().includes('/api/auth/me') && response.request().method() === 'GET'
		);
		await page.goto('/inventory', { waitUntil: 'domcontentloaded' });
		expect((await refreshedMe).status()).toBe(200);

		const pickedDialog = await openOrder(page, 'PICKED');
		const saveAfterRevocation = await attemptHeaderUpdate(pickedDialog, false);
		await expect(saveAfterRevocation).toBeDisabled();
		await expect(pickedDialog.getByRole('button', { name: /Liberar|Rilascia|Release/i })).toHaveCount(0);
		expect(api.updateCount()).toBe(0);
	});

	test('ADMIN conserva el bypass de full-edit', async ({ page }) => {
		await login(page, 'admin');
		const api = await mockSalesOrderApi(page, 'PICKED');
		const dialog = await openOrder(page, 'PICKED');
		const save = await attemptHeaderUpdate(dialog);
		await expect(save).toBeEnabled();
		await save.click();
		await expect.poll(api.updateCount).toBe(1);
	});
});
