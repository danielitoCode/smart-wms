import { getContext } from 'svelte';
import { createInventoryDependencies } from '../../di/inventory.dependencies';
import type {
	CycleCountDetail,
	CycleCountSubmitResult,
	CycleCountSummary
} from '../../domain/entity/CycleCount';
import { canSubmitCycleCount } from '../../domain/entity/CycleCount';
import { toUserMessage } from '../../../../infrastructure/errors/ApiError';
import { beginWarehouseScopedRequest } from '../../../../infrastructure/warehouse/WarehouseRequestScope';
import type { WarehouseSelectionState } from '../../../warehouses/ui/state/warehouseSelectionState.svelte';

const deps = createInventoryDependencies();

export function createCycleCountState(selection = getContext<WarehouseSelectionState | undefined>('warehouseSelection')) {
	let binIdsInput = $state('');
	let created = $state<CycleCountSummary[]>([]);
	let selectedCountId = $state<number | null>(null);
	let detail = $state<CycleCountDetail | null>(null);
	/** Counted quantities keyed by snapshot countLineId. */
	let countsByLine = $state<Record<number, number>>({});
	let submitResult = $state<CycleCountSubmitResult | null>(null);
	let loading = $state(false);
	let busy = $state(false);
	let error = $state<string | null>(null);
	let info = $state<string | null>(null);
	let requestVersion = 0;

	function requireWarehouseId(): number {
		if (!selection) throw new Error('No se pudo validar el contexto del almacén.');
		return selection.requireWarehouseId();
	}

	function resetForWarehouseChange() {
		requestVersion++;
		binIdsInput = '';
		created = [];
		selectedCountId = null;
		detail = null;
		countsByLine = {};
		submitResult = null;
		error = null;
		info = null;
		loading = false;
		busy = false;
	}

	async function create() {
		if (busy || loading) return false;
		let warehouseId: number;
		try { warehouseId = requireWarehouseId(); }
		catch (err) { error = toUserMessage(err, 'Selecciona un almacén autorizado antes de crear conteos.'); return false; }
		const rawBinIds = binIdsInput
			.split(/[\\s,;]+/)
			.map((value) => value.trim())
			.filter(Boolean);
		const binIds = rawBinIds.map(Number);
		if (binIds.length === 0 || binIds.some((id) => !Number.isInteger(id) || id <= 0)) {
			error = 'Indica uno o más bin_id enteros positivos';
			return false;
		}
		if (new Set(binIds).size !== binIds.length) {
			error = 'No repitas identificadores de ubicación';
			return false;
		}

		const version = ++requestVersion;
		const scope = beginWarehouseScopedRequest();
		busy = true;
		error = null;
		info = null;
		submitResult = null;
		try {
			const result = await deps.createCycleCount.execute(warehouseId, binIds);
			if (!scope.isCurrent() || version !== requestVersion || selection?.warehouseId !== warehouseId) return false;
			if (result.some((count) => count.warehouseId !== warehouseId)) throw new Error('El servidor devolvió conteos fuera del almacén activo.');
			created = result;
			info = `Creados ${created.length} conteo(s)`;
			busy = false;
			if (created[0]) await loadDetail(created[0].countId);
			return true;
		} catch (err) {
			if (scope.isCurrent() && version === requestVersion) error = toUserMessage(err, 'No se pudo crear el cycle count');
			return false;
		} finally {
			scope.release();
			if (scope.isCurrent() && version === requestVersion) busy = false;
		}
	}

	async function loadDetail(countId: number, preserveSubmitResult = false) {
		if (loading || busy) return false;
		let warehouseId: number;
		try { warehouseId = requireWarehouseId(); }
		catch (err) { error = toUserMessage(err, 'Selecciona un almacén autorizado para consultar el conteo.'); return false; }
		if (!Number.isInteger(countId) || countId <= 0) {
			error = 'countId inválido';
			return false;
		}
		const version = ++requestVersion;
		const scope = beginWarehouseScopedRequest();
		loading = true;
		error = null;
		selectedCountId = countId;
		if (!preserveSubmitResult) submitResult = null;
		try {
			const result = await deps.getCycleCount.execute(countId);
			if (!scope.isCurrent() || version !== requestVersion || selection?.warehouseId !== warehouseId) return false;
			if (result.warehouseId !== warehouseId) throw new Error('El conteo no pertenece al almacén activo.');
			detail = result;
			// Blind-count behavior: do not seed counted values from expected stock.
			const next: Record<number, number> = {};
			for (const line of result.lines) next[line.countLineId] = line.countedQuantity ?? 0;
			countsByLine = next;
			return true;
		} catch (err) {
			if (scope.isCurrent() && version === requestVersion) {
				error = toUserMessage(err, 'No se pudo cargar el conteo');
				detail = null;
			}
			return false;
		} finally {
			scope.release();
			if (scope.isCurrent() && version === requestVersion) loading = false;
		}
	}

	function setCounted(countLineId: number, value: number) {
		const n = Number.isFinite(value) ? Math.trunc(value) : 0;
		countsByLine = { ...countsByLine, [countLineId]: Math.min(1_000_000, Math.max(0, n)) };
	}

	async function submit() {
		if (!detail || busy || loading) return false;
		let warehouseId: number;
		try { warehouseId = requireWarehouseId(); }
		catch (err) { error = toUserMessage(err, 'Selecciona un almacén autorizado antes de enviar el conteo.'); return false; }
		if (detail.warehouseId !== warehouseId) { error = 'El conteo no pertenece al almacén activo.'; return false; }
		if (!canSubmitCycleCount(detail.status)) {
			error = `El conteo está en estado ${detail.status} y no admite envío`;
			return false;
		}
		if (detail.lines.length === 0) {
			error = 'El conteo no tiene líneas; añade un producto inesperado antes de enviarlo';
			return false;
		}
		for (const line of detail.lines) {
			const quantity = countsByLine[line.countLineId];
			if (!Number.isInteger(quantity) || quantity < 0 || quantity > 1_000_000) {
				error = `Cantidad inválida en línea ${line.sku || line.countLineId}`;
				return false;
			}
		}

		const version = ++requestVersion;
		const scope = beginWarehouseScopedRequest();
		busy = true;
		error = null;
		info = null;
		submitResult = null;
		const countId = detail.countId;
		try {
			const lines = detail.lines.map((line) => ({
				countLineId: line.countLineId,
				countedQuantity: countsByLine[line.countLineId] ?? 0
			}));
			const result = await deps.submitCycleCount.execute(countId, lines);
			if (!scope.isCurrent() || version !== requestVersion || selection?.warehouseId !== warehouseId) return false;
			submitResult = result;
			info = `Conteo ${result.status} · variaciones ${result.linesWithVariance}`;
			return true;
		} catch (err) {
			if (scope.isCurrent() && version === requestVersion) error = toUserMessage(err, 'No se pudo enviar el conteo');
			return false;
		} finally {
			scope.release();
			if (scope.isCurrent() && version === requestVersion) {
				busy = false;
				if (submitResult) await loadDetail(countId, true);
			}
		}
	}

	return {
		get warehouseId() { return selection?.warehouseId ?? null; },
		get warehouseContextInitialized() { return selection?.initialized ?? false; },
		get warehouseGeneration() { return selection?.generation ?? 0; },
		get binIdsInput() { return binIdsInput; },
		get created() { return created; },
		get selectedCountId() { return selectedCountId; },
		get detail() { return detail; },
		get countsByLine() { return countsByLine; },
		get submitResult() { return submitResult; },
		get loading() { return loading; },
		get busy() { return busy; },
		get error() { return error; },
		get info() { return info; },
		setBinIdsInput: (value: string) => { binIdsInput = value; },
		setCounted,
		resetForWarehouseChange,
		create,
		loadDetail,
		submit
	};
}
