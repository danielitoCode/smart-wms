import { getContext } from 'svelte';
import { createPutawayDependencies, type PutawayDependencies } from '../../di/putaway.dependencies';
import type { ConfirmPutawayResult, PendingPutawayItem, StagingBinSummary, PutawaySuggestion } from '../../domain/entity/Putaway';
import { toUserMessage } from '../../../../infrastructure/errors/ApiError';
import { beginWarehouseScopedRequest } from '../../../../infrastructure/warehouse/WarehouseRequestScope';
import type { WarehouseSelectionState } from '../../../warehouses/ui/state/warehouseSelectionState.svelte';

export function createPutawayState(
	dependencies: PutawayDependencies = createPutawayDependencies(),
	selection = getContext<WarehouseSelectionState | undefined>('warehouseSelection')
) {
	let items = $state<PendingPutawayItem[]>([]);
	let stagingBins = $state<StagingBinSummary[]>([]);
	let toBinByKey = $state<Record<string, string>>({});
	let toBarcodeByKey = $state<Record<string, string>>({});
	let suggestions = $state<Record<string, PutawaySuggestion>>({});
	let loading = $state(false);
	let submittingKey = $state<string | null>(null);
	let error = $state<string | null>(null);
	let feedback = $state<string | null>(null);
	let lastResult = $state<ConfirmPutawayResult | null>(null);
	let loadedOnce = $state(false);
	let loadedWarehouseId: number | null = null;
	let requestVersion = 0;

	function keyOf(item: PendingPutawayItem) { return String(item.inventoryId); }
	function requireWarehouseId(): number {
		if (!selection) throw new Error('No se pudo validar el contexto del almacén.');
		return selection.requireWarehouseId();
	}

	function resetForWarehouseChange() {
		requestVersion++;
		loadedWarehouseId = null;
		items = [];
		stagingBins = [];
		toBinByKey = {};
		toBarcodeByKey = {};
		suggestions = {};
		lastResult = null;
		loadedOnce = false;
		loading = false;
		submittingKey = null;
		error = null;
		feedback = null;
	}

	async function load() {
		if (loading || submittingKey != null) return false;
		let warehouseId: number;
		try { warehouseId = requireWarehouseId(); }
		catch (err) {
			resetForWarehouseChange();
			error = toUserMessage(err, 'Selecciona un almacén autorizado antes de consultar Putaway.');
			return false;
		}
		const version = ++requestVersion;
		const scope = beginWarehouseScopedRequest();
		loading = true;
		error = null;
		feedback = null;
		lastResult = null;
		try {
			const [pending, summary] = await Promise.all([
				dependencies.listPending.execute(warehouseId),
				dependencies.stagingSummary.execute(warehouseId)
			]);
			if (!scope.isCurrent() || version !== requestVersion || selection?.warehouseId !== warehouseId) return false;
			items = pending;
			stagingBins = summary;
			loadedWarehouseId = warehouseId;
			toBinByKey = Object.fromEntries(pending.filter(item => item.suggestedBin).map(item => [keyOf(item), String(item.suggestedBin!.binId)]));
			toBarcodeByKey = {};
			loadedOnce = true;
			return true;
		} catch (err) {
			if (scope.isCurrent() && version === requestVersion) {
				error = toUserMessage(err, 'No se pudo cargar la mercancía pendiente de ubicación');
				items = [];
				stagingBins = [];
				toBinByKey = {};
				toBarcodeByKey = {};
				suggestions = {};
				loadedWarehouseId = null;
				loadedOnce = false;
			}
			return false;
		} finally {
			scope.release();
			if (scope.isCurrent() && version === requestVersion) loading = false;
		}
	}

	function requireLoadedWarehouseId(): number {
		const warehouseId = requireWarehouseId();
		if (loadedWarehouseId !== warehouseId) throw new Error('La lista de Putaway no corresponde al almacén activo. Actualiza las tareas antes de continuar.');
		return warehouseId;
	}

	function setToBin(item: PendingPutawayItem, value: string) {
		toBinByKey = { ...toBinByKey, [keyOf(item)]: value };
	}
	function setToBarcode(item: PendingPutawayItem, value: string) {
		toBarcodeByKey = { ...toBarcodeByKey, [keyOf(item)]: value };
	}

	async function suggest(item: PendingPutawayItem) {
		let warehouseId: number;
		try { warehouseId = requireLoadedWarehouseId(); }
		catch (err) { error = toUserMessage(err, 'Selecciona un almacén autorizado y actualiza Putaway.'); return null; }
		const version = ++requestVersion;
		const scope = beginWarehouseScopedRequest();
		error = null;
		try {
			const result = await dependencies.suggestDestination.execute(item.itemId);
			if (!scope.isCurrent() || version !== requestVersion || selection?.warehouseId !== warehouseId) return null;
			suggestions = { ...suggestions, [keyOf(item)]: result };
			const bin = result.suggestedBin;
			if (bin) {
				toBinByKey = { ...toBinByKey, [keyOf(item)]: String(bin.binId) };
				feedback = 'Destino sugerido actualizado: ' + bin.binCode;
			} else {
				const remaining = { ...toBinByKey };
				delete remaining[keyOf(item)];
				toBinByKey = remaining;
				feedback = 'No existe una ubicación preferida o predeterminada válida para este producto';
			}
			return result;
		} catch (err) {
			if (scope.isCurrent() && version === requestVersion) error = toUserMessage(err, 'No se pudo obtener la sugerencia de ubicación');
			return null;
		} finally { scope.release(); }
	}

	async function updatePreferred(item: PendingPutawayItem) {
		let warehouseId: number;
		try { warehouseId = requireLoadedWarehouseId(); }
		catch (err) { error = toUserMessage(err, 'Selecciona un almacén autorizado y actualiza Putaway.'); return false; }
		const suggestion = suggestions[keyOf(item)];
		const binId = suggestion ? suggestion.suggestedBin?.binId : item.suggestedBin?.binId;
		if (!binId) {
			error = 'No hay una ubicación Pickable sugerida para establecer como preferida';
			return false;
		}
		const version = ++requestVersion;
		const scope = beginWarehouseScopedRequest();
		try {
			const result = await dependencies.updatePreferredBin.execute(item.itemId, binId);
			if (!scope.isCurrent() || version !== requestVersion || selection?.warehouseId !== warehouseId) return false;
			feedback = result.message;
			return await load();
		} catch (err) {
			if (scope.isCurrent() && version === requestVersion) error = toUserMessage(err, 'No se pudo actualizar la ubicación preferida');
			return false;
		} finally { scope.release(); }
	}

	async function confirm(item: PendingPutawayItem) {
		if (loading || submittingKey != null) return false;
		let warehouseId: number;
		try { warehouseId = requireLoadedWarehouseId(); }
		catch (err) { error = toUserMessage(err, 'Selecciona un almacén autorizado y actualiza Putaway antes de confirmar.'); return false; }
		const k = keyOf(item);
		const barcode = toBarcodeByKey[k]?.trim();
		const toBinId = Number(toBinByKey[k]);
		if (!barcode && (!Number.isInteger(toBinId) || toBinId <= 0)) {
			error = 'Escanea el código de barras del destino o selecciona una ubicación válida';
			return false;
		}
		if (!barcode && toBinId === item.binId) {
			error = 'El bin destino debe ser distinto del origen (' + item.binCode + ')';
			return false;
		}
		const version = ++requestVersion;
		const scope = beginWarehouseScopedRequest();
		submittingKey = k;
		error = null;
		feedback = null;
		try {
			const result = await dependencies.confirm.execute({
				itemId: item.itemId,
				...(item.binBarcode ? { fromBinBarcode: item.binBarcode } : { fromBinId: item.binId }),
				...(barcode ? { toBinBarcode: barcode } : { toBinId }),
				quantity: item.quantity,
				lotNumber: item.lotNumber
			});
			if (!scope.isCurrent() || version !== requestVersion || selection?.warehouseId !== warehouseId) return false;
			scope.release();
			submittingKey = null;
			await load();
			if (selection?.warehouseId !== warehouseId) return false;
			lastResult = result;
			feedback = 'Put-away completado: ' + result.item + ' · ' + result.fromBin + ' → ' + result.toBin;
			return true;
		} catch (err) {
			if (scope.isCurrent() && version === requestVersion) error = toUserMessage(err, 'No se pudo confirmar el put-away');
			return false;
		} finally {
			scope.release();
			if (scope.isCurrent() && version === requestVersion) submittingKey = null;
		}
	}

	return {
		get warehouseId() { return selection?.warehouseId ?? null; },
		get warehouseContextInitialized() { return selection?.initialized ?? false; },
		get warehouseGeneration() { return selection?.generation ?? 0; },
		get items() { return items; },
		get stagingBins() { return stagingBins; },
		get toBinByKey() { return toBinByKey; },
		get toBarcodeByKey() { return toBarcodeByKey; },
		get suggestions() { return suggestions; },
		get loading() { return loading; },
		get submittingKey() { return submittingKey; },
		get error() { return error; },
		get feedback() { return feedback; },
		get lastResult() { return lastResult; },
		get loadedOnce() { return loadedOnce; },
		setToBin, setToBarcode, load, confirm, suggest, updatePreferred, keyOf, resetForWarehouseChange
	};
}
