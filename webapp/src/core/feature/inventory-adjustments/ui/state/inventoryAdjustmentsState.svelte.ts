import { createInventoryAdjustmentsDependencies } from '../../di/inventoryAdjustments.dependencies';
import type {
	CreateInventoryAdjustment,
	InventoryAdjustment,
	InventoryAdjustmentDecision,
	InventoryAdjustmentStatus
} from '../../domain/entity/InventoryAdjustment';
import { toUserMessage } from '../../../../infrastructure/errors/ApiError';

const dependencies = createInventoryAdjustmentsDependencies();

export function createInventoryAdjustmentsState() {
	let rows = $state<InventoryAdjustment[]>([]);
	let loading = $state(false);
	let saving = $state(false);
	let error = $state<string | null>(null);
	let pendingOnly = $state(false);
	let loadRequestSequence = 0;
	let detailRequestSequence = 0;

	function clear(): void {
		loadRequestSequence += 1;
		detailRequestSequence += 1;
		rows = [];
		loading = false;
		error = null;
		pendingOnly = false;
	}

	async function getDetail(adjustmentId: number, warehouseId: number | null) {
		const requestId = ++detailRequestSequence;
		error = null;
		try {
			const result = await dependencies.detail.execute(adjustmentId, warehouseId);
			return requestId === detailRequestSequence ? result : null;
		} catch (cause) {
			if (requestId === detailRequestSequence) {
				error = toUserMessage(cause, 'No se pudo cargar el detalle del ajuste');
			}
			return null;
		}
	}

	async function load(
		warehouseId: number | null,
		options: { pendingOnly?: boolean; status?: InventoryAdjustmentStatus | null } = {}
	) {
		const requestId = ++loadRequestSequence;
		loading = true;
		error = null;
		pendingOnly = options.pendingOnly ?? false;
		try {
			const query = { warehouseId, page: 1, perPage: 200 };
			const result = pendingOnly
				? await dependencies.pending.execute(query)
				: await dependencies.list.execute({ ...query, status: options.status ?? null });
			if (requestId === loadRequestSequence) rows = result;
		} catch (cause) {
			if (requestId === loadRequestSequence) {
				error = toUserMessage(cause, 'No se pudieron cargar los ajustes');
				rows = [];
			}
		} finally {
			if (requestId === loadRequestSequence) loading = false;
		}
	}

	async function createDirect(input: CreateInventoryAdjustment, warehouseId: number | null) {
		if (saving) return false;
		saving = true;
		error = null;
		try {
			await dependencies.createDirect.execute(input);
			await load(warehouseId);
			return true;
		} catch (cause) {
			error = toUserMessage(cause, 'No se pudo aplicar el ajuste directo');
			return false;
		} finally {
			saving = false;
		}
	}

	async function review(decision: InventoryAdjustmentDecision, warehouseId: number | null) {
		if (saving) return false;
		saving = true;
		error = null;
		try {
			if (decision.action === 'approve') {
				await dependencies.approve.execute(decision.adjustmentId);
			} else {
				await dependencies.reject.execute(decision.adjustmentId, decision.rejectionReason ?? '');
			}
			await load(warehouseId, { pendingOnly: true });
			return true;
		} catch (cause) {
			error = toUserMessage(cause, 'No se pudo revisar el ajuste');
			return false;
		} finally {
			saving = false;
		}
	}

	return {
		get rows() { return rows; },
		get loading() { return loading; },
		get saving() { return saving; },
		get error() { return error; },
		get pendingOnly() { return pendingOnly; },
		clear,
		load,
		getDetail,
		createDirect,
		review
	};
}
