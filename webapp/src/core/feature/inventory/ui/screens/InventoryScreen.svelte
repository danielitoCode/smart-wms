<script lang="ts">
	import UiStatePanel from '#lib/components/UiStatePanel.svelte';
	import UiLoader from '../../../../../lib/components/UiLoader.svelte';
	import { getContext } from 'svelte';
	import type { I18nState } from '#lib/i18n/i18n.svelte.ts';
	import PageHeader from '../../../../../lib/components/PageHeader.svelte';
	import UiBanner from '../../../../../lib/components/UiBanner.svelte';
	import { createInventoryOverviewState } from '../state/inventoryState.svelte';

	const i18n = getContext<I18nState>('i18n');
	const vm = createInventoryOverviewState();
	let warehouseInput = $state('');
	let binInput = $state('');
	let itemInput = $state('');
	let searchInput = $state('');
	let itemBarcodeInput = $state('');
	let binBarcodeInput = $state('');
	let sortKey = $state<'sku' | 'itemName' | 'binCode' | 'quantityOnHand' | 'quantityAvailable' | null>(null);
	let sortDirection = $state<'asc' | 'desc'>('asc');

	const sortedItems = $derived.by(() => {
		const source = vm.items;
		const rows = Array.isArray(source) ? [...source] : [];
		const key = sortKey;
		if (key === null) return rows;
		return rows.sort((left, right) => {
			const a = left[key];
			const b = right[key];
			const comparison = typeof a === 'number' && typeof b === 'number'
				? a - b
				: String(a ?? '').localeCompare(String(b ?? ''), undefined, { numeric: true });
			return sortDirection === 'asc' ? comparison : -comparison;
		});
	});

	// The protected layout bootstraps the shared warehouse catalog asynchronously.
	// Wait until that context is initialized before mounting Inventory queries.
	let warehouseContextWasReady = false;
	$effect(() => {
		const ready = vm.warehouseContextInitialized;
		if (!ready) {
			warehouseContextWasReady = false;
			return;
		}
		if (warehouseContextWasReady) return;
		warehouseContextWasReady = true;
		void vm.initialize().then(() => {
			warehouseInput = vm.warehouseId == null ? '' : String(vm.warehouseId);
		});
	});

	let lastGeneration = $state(-1);
	$effect(() => {
		const generation = vm.generation;
		if (lastGeneration < 0) {
			lastGeneration = generation;
			return;
		}
		if (generation !== lastGeneration) {
			lastGeneration = generation;
			vm.invalidate();
			binInput = '';
			void vm.load().then(() => {
				warehouseInput = vm.warehouseId == null ? '' : String(vm.warehouseId);
			});
		}
	});

	function toggleSort(key: NonNullable<typeof sortKey>) {
		if (sortKey === key) {
			sortDirection = sortDirection === 'asc' ? 'desc' : 'asc';
		} else {
			sortKey = key;
			sortDirection = 'asc';
		}
	}

	function applyFilters(event: SubmitEvent) {
		event.preventDefault();
		const nextWarehouseId = warehouseInput.trim() ? Number(warehouseInput) : undefined;
		if (nextWarehouseId !== vm.warehouseId) binInput = '';
		vm.clearLookups();
		vm.setWarehouseId(nextWarehouseId);
		vm.setBinId(binInput.trim() ? Number(binInput) : undefined);
		vm.setItemId(itemInput.trim() ? Number(itemInput) : undefined);
		vm.setQuery(searchInput);
		void vm.applyFilters();
	}

	function submitItemBarcode(event: SubmitEvent) {
		event.preventDefault();
		void vm.lookupBarcode(itemBarcodeInput);
	}

	function submitBinBarcode(event: SubmitEvent) {
		event.preventDefault();
		void vm.lookupBinContents(binBarcodeInput);
}

	function clearFilters() {
		warehouseInput = vm.warehouseId == null ? '' : String(vm.warehouseId);
		binInput = '';
		itemInput = '';
		searchInput = '';
		vm.clearLookups();
		vm.setBinId(undefined);
		vm.setItemId(undefined);
		vm.setQuery('');
		void vm.applyFilters();
	}
</script>

<section class="inventory page">
	<PageHeader
		title={i18n.t('Inventario')}
		subtitle={i18n.t('Consulta las existencias por producto, ubicación y lote.')}
	/>

	<form class="filters" onsubmit={applyFilters}>
		<label>
			{i18n.t('Almacén')}
			<select bind:value={warehouseInput} disabled>

				{#each vm.warehouses as wh (wh.id)}
					<option value={String(wh.id)}>{wh.code ?? wh.name ?? wh.id}</option>
				{/each}
			</select>
		</label>
		<label>
			{i18n.t('Ubicación')}
			<select bind:value={binInput} disabled={vm.loading || !warehouseInput}>
				<option value="">{i18n.t('Todas')}</option>
				{#each vm.bins as bin (bin.id)}
					<option value={String(bin.id)}>{bin.code ?? bin.id}</option>
				{/each}
			</select>
		</label>
		<label>
			{i18n.t('Item ID')}
			<input type="number" min="1" bind:value={itemInput} disabled={vm.loading} />
		</label>
		<label class="search">
			{i18n.t('Búsqueda')}
			<input type="search" bind:value={searchInput} placeholder={i18n.t('SKU, nombre…')} disabled={vm.loading} />
		</label>
		<div class="filter-actions">
			<button type="submit" class="accent" disabled={vm.loading}>{vm.loading ? i18n.t('Cargando…') : i18n.t('Filtrar')}</button>
			<button type="button" class="secondary" onclick={clearFilters} disabled={vm.loading}>{i18n.t('Limpiar')}</button>
		</div>
	</form>

	<div class="scanner-tools">
		<form class="scanner-form" onsubmit={submitItemBarcode}>
			<label for="item-barcode">{i18n.t('Buscar producto por código')}</label>
			<div class="scanner-control">
				<input id="item-barcode" bind:value={itemBarcodeInput} autocomplete="off" placeholder={i18n.t('Escanea SKU, UPC o alias')} disabled={vm.lookupLoading || vm.warehouseId == null} />
				<button type="submit" class="accent" disabled={vm.lookupLoading || vm.warehouseId == null || !itemBarcodeInput.trim()}>{i18n.t('Buscar producto')}</button>
			</div>
		</form>
		<form class="scanner-form" onsubmit={submitBinBarcode}>
			<label for="bin-barcode">{i18n.t('Consultar contenido de ubicación')}</label>
			<div class="scanner-control">
				<input id="bin-barcode" bind:value={binBarcodeInput} autocomplete="off" placeholder={i18n.t('Escanea barcode o código de bin')} disabled={vm.lookupLoading || vm.warehouseId == null} />
				<button type="submit" class="accent" disabled={vm.lookupLoading || vm.warehouseId == null || !binBarcodeInput.trim()}>{i18n.t('Consultar bin')}</button>
			</div>
		</form>
	</div>
	{#if vm.lookupLoading}
		<UiLoader label={i18n.t('Consultando código…')} />
	{/if}
	{#if vm.lookupError}
		<UiBanner tone="error" message={vm.lookupError} />
	{/if}
	{#if vm.itemBarcodeResult}
		<div class="lookup-result" role="status">
			<strong>{i18n.t('Producto localizado')}: {vm.itemBarcodeResult.sku}</strong>
			<span>{vm.itemBarcodeResult.itemName} · {i18n.t('Almacén')}: {vm.warehouses.find(wh => wh.id === vm.warehouseId)?.code ?? vm.warehouseId}</span>
			{#if vm.itemBarcodeResult.upc}<span class="mono">{i18n.t('UPC')}: {vm.itemBarcodeResult.upc}</span>{/if}
		</div>
	{/if}
	{#if vm.binContentsResult}
		<div class="lookup-result" role="status">
			<strong>{i18n.t('Contenido de ubicación')}: {vm.binContentsResult.bin.code}</strong>
			<span>{vm.binContentsResult.bin.zoneName ?? '—'} · {i18n.t('Almacén')}: {vm.warehouses.find(wh => wh.id === vm.binContentsResult?.bin.warehouseId)?.code ?? vm.binContentsResult.bin.warehouseId}</span>
			<span>{vm.binContentsResult.items.length} {i18n.t('líneas de inventario')}</span>
			{#if vm.binContentsResult.items.length > 0}
				<div class="lookup-items">
					{#each vm.binContentsResult.items as row}
						<div><span class="mono">{row.sku}</span><span>{row.itemName}</span><span>{i18n.t('En mano')}: {row.quantityOnHand}</span><span>{i18n.t('Asignado')}: {row.quantityAllocated}</span><span>{i18n.t('Disponible')}: {row.quantityAvailable}</span><span>{row.lotNumber ?? '—'}</span></div>
					{/each}
				</div>
			{:else}
				<p>{i18n.t('La ubicación no contiene existencias.')}</p>
			{/if}
		</div>
	{/if}

	{#if vm.error}
		<UiBanner tone="error" message={vm.error}>
			{#snippet action()}
				<button type="button" onclick={() => void vm.load()}>{i18n.t('Reintentar')}</button>
			{/snippet}
		</UiBanner>
	{:else if vm.loading && !vm.loadedOnce}
		<UiStatePanel kind="loading" title={i18n.t('Cargando inventario')} message={i18n.t('Estamos consultando las existencias del almacén seleccionado.')} />
	{:else if sortedItems.length === 0}
		<UiStatePanel kind="empty" title={i18n.t('Sin existencias')} message={i18n.t('Todavía no hay existencias registradas para los filtros seleccionados.')} />
	{:else}
		<div class="table-meta">
			<span>{i18n.t('Total')}: {vm.total}</span>
		</div>
		<div class="table-wrap">
			<table>
				<thead>
					<tr>
						<th><button type="button" class="sort" onclick={() => toggleSort('sku')}>{i18n.t('SKU')}</button></th>
						<th><button type="button" class="sort" onclick={() => toggleSort('itemName')}>{i18n.t('Nombre')}</button></th>
						<th><button type="button" class="sort" onclick={() => toggleSort('binCode')}>{i18n.t('Ubicación')}</button></th>
						<th class="qty"><button type="button" class="sort" onclick={() => toggleSort('quantityOnHand')}>{i18n.t('En mano')}</button></th>
						<th class="qty"><button type="button" class="sort" onclick={() => toggleSort('quantityAvailable')}>{i18n.t('Disponible')}</button></th>
						<th>{i18n.t('Lote')}</th>
						<th>{i18n.t('Estado')}</th>
					</tr>
				</thead>
				<tbody>
					{#each sortedItems as row (row.inventoryId)}
						<tr>
							<td class="mono">{row.sku ?? row.itemId}</td>
							<td>{row.itemName ?? '—'}</td>
							<td class="mono">{row.binCode ?? row.binId}</td>
							<td class="qty">{row.quantityOnHand}</td>
							<td class="qty">{row.quantityAvailable}</td>
							<td>{row.lotNumber ?? '—'}</td>
							<td>
								{#if row.quantityOnHand <= 0}
									<span class="status out">{i18n.t('Sin stock')}</span>
								{:else if row.quantityAvailable <= 0}
									<span class="status allocated">{i18n.t('Sin disponibilidad')}</span>
								{:else}
									<span class="status ok">{i18n.t('Disponible')}</span>
								{/if}
							</td>
						</tr>
					{/each}
				</tbody>
			</table>
		</div>
		{#if vm.loading}
			<UiLoader label={i18n.t('Actualizando…')} />
		{/if}
		<nav class="pagination" aria-label={i18n.t('Paginación del inventario')}>
			<button type="button" class="secondary" onclick={() => vm.setPage(vm.page - 1)} disabled={vm.page <= 1 || vm.loading}>
				{i18n.t('Anterior')}
			</button>
			<span>{vm.page} / {vm.pages}</span>
			<button type="button" class="secondary" onclick={() => vm.setPage(vm.page + 1)} disabled={vm.page >= vm.pages || vm.loading}>
				{i18n.t('Siguiente')}
			</button>
		</nav>
	{/if}
</section>

<style>
	.scanner-tools { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:.8rem; margin:0 0 1rem; }
	.scanner-form,.lookup-result { display:flex; flex-direction:column; gap:.5rem; padding:.9rem 1rem; border:1px solid var(--line); border-radius:12px; background:var(--card); }
	.scanner-form label { color:var(--slate); font-size:.8rem; font-weight:600; }
	.scanner-control { display:flex; gap:.5rem; }
	.scanner-control input { min-width:0; flex:1; }
	.lookup-result { margin:.8rem 0; color:var(--slate); font-size:.85rem; }
	.lookup-result strong { color:var(--ink); }
	.lookup-items { display:grid; gap:.4rem; margin-top:.35rem; }
	.lookup-items > div { display:flex; flex-wrap:wrap; gap:.45rem 1rem; padding:.5rem; border:1px solid var(--line); border-radius:8px; }
	.filters {
		display: flex;
		flex-wrap: wrap;
		align-items: flex-end;
		gap: 0.75rem 1rem;
		margin-bottom: 1.15rem;
		padding: 0.9rem 1.05rem;
		border: 1px solid var(--line);
		border-radius: 12px;
		background: var(--card);
	}
	.filters label {
		display: flex;
		flex-direction: column;
		gap: 0.35rem;
		min-width: 10rem;
		color: var(--slate);
		font-size: var(--fs-sm, 0.8125rem);
		font-weight: 500;
	}
	.filters .search { flex: 1 1 18rem; }
	.filter-actions { display: flex; gap: 0.5rem; align-items: center; }
	.table-meta, .pagination {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 0.75rem;
		color: var(--slate);
		font-size: var(--fs-sm, 0.8125rem);
		margin: 0.65rem 0;
	}
	.table-wrap { overflow: auto; border: 1px solid var(--line); border-radius: 10px; }
	table { width: 100%; border-collapse: collapse; white-space: nowrap; font-size: 0.82rem; }
	th, td { padding: 0.65rem 0.75rem; text-align: left; border-bottom: 1px solid var(--line); }
	th { color: var(--slate); font-size: 0.7rem; font-weight: 650; text-transform: uppercase; letter-spacing: 0.04em; }
	.sort { border: 0; padding: 0; background: transparent; color: inherit; font: inherit; cursor: pointer; }
	.qty { text-align: right; font-variant-numeric: tabular-nums; }
	.mono { font-family: var(--font-mono, monospace); }
	.status { display: inline-flex; border-radius: 999px; padding: 0.2rem 0.5rem; font-size: 0.7rem; font-weight: 650; }
	.status.out { color: var(--danger); background: color-mix(in srgb, var(--danger) 12%, transparent); }
	.status.allocated { color: var(--warning, #a66b12); background: color-mix(in srgb, var(--warning, #a66b12) 12%, transparent); }
	.status.ok { color: var(--success, #24734b); background: color-mix(in srgb, var(--success, #24734b) 12%, transparent); }
	.pagination { justify-content: center; }
	@media (max-width: 640px) {
		.scanner-tools { grid-template-columns:1fr; }
		.scanner-control { flex-direction:column; }
		.filters label { flex: 1 1 100%; }
		.filter-actions { width: 100%; }
	}
</style>
