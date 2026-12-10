import { getContext } from 'svelte';
import { createPurchaseOrdersDependencies } from '../../di/purchaseOrders.dependencies';
import type {
  AddPurchaseOrderLine, CreatePurchaseOrder, ListPurchaseOrdersParams, PurchaseOrder,
  PurchaseOrderPage, PurchaseOrderReceipt, UpdatePurchaseOrder
} from '../../domain/entity/PurchaseOrder';
import type { WarehouseSelectionState } from '../../../warehouses/ui/state/warehouseSelectionState.svelte';
import { toUserMessage } from '../../../../infrastructure/errors/ApiError';

const dependencies = createPurchaseOrdersDependencies();

export function createPurchaseOrdersState() {
  const warehouseSelection = getContext<WarehouseSelectionState | undefined>('warehouseSelection');
  let page = $state<PurchaseOrderPage>({ items: [], total: 0, page: 1, perPage: 50, pages: 1 });
  let selected = $state<PurchaseOrder | null>(null);
  let receipts = $state<PurchaseOrderReceipt[]>([]);
  let listLoading = $state(false);
  let detailLoading = $state(false);
  let saving = $state(false);
  let error = $state<string | null>(null);
  let receiptsError = $state<string | null>(null);
  let filters = $state<ListPurchaseOrdersParams>({ page: 1, perPage: 50, status: '', includeArchived: false });
  let listRequestId = 0;
  let detailRequestId = 0;
  let mutationRequestId = 0;
  let currentWarehouseId: number | null | undefined = undefined;

  function requireActiveWarehouse(): number {
    if (!warehouseSelection) throw new Error('No se pudo validar el contexto del almacén.');
    return warehouseSelection.requireWarehouseId();
  }

  function isCurrent(scope: ReturnType<WarehouseSelectionState['beginScopedRequest']>, warehouseId: number): boolean {
    try {
      return scope.isCurrent() && requireActiveWarehouse() === warehouseId;
    } catch {
      return false;
    }
  }

  function clearDetail() {
    detailRequestId += 1;
    selected = null;
    receipts = [];
    receiptsError = null;
    detailLoading = false;
  }

  async function load(warehouseId: number | null) {
    const requestId = ++listRequestId;
    let activeId: number;
    try {
      activeId = requireActiveWarehouse();
      if (warehouseId !== activeId) throw new Error('El almacén solicitado ya no coincide con el almacén activo.');
    } catch (cause) {
      page = { ...page, items: [], total: 0 };
      error = toUserMessage(cause, 'Selecciona un almacén autorizado.');
      listLoading = false;
      clearDetail();
      return false;
    }

    if (currentWarehouseId !== activeId) {
      currentWarehouseId = activeId;
      clearDetail();
    }
    const scope = warehouseSelection!.beginScopedRequest();
    listLoading = true;
    error = null;
    try {
      const result = await dependencies.list.execute({ ...filters, warehouseId: activeId }, scope.signal);
      if (!isCurrent(scope, activeId) || requestId !== listRequestId) return false;
      if (result.items.some(order => order.warehouseId !== activeId)) {
        throw new Error('La respuesta contiene órdenes de otro almacén.');
      }
      page = result;
      return true;
    } catch (cause) {
      if (!isCurrent(scope, activeId) || requestId !== listRequestId) return false;
      error = toUserMessage(cause, 'No se pudieron cargar las órdenes de compra');
      page = { ...page, items: [], total: 0 };
      return false;
    } finally {
      scope.release();
      if (requestId === listRequestId) listLoading = false;
    }
  }

  async function detail(id: number) {
    const requestId = ++detailRequestId;
    let activeId: number;
    try { activeId = requireActiveWarehouse(); }
    catch (cause) {
      clearDetail();
      error = toUserMessage(cause, 'Selecciona un almacén autorizado.');
      return false;
    }
    const scope = warehouseSelection!.beginScopedRequest();
    detailLoading = true;
    error = null;
    selected = null;
    receipts = [];
    receiptsError = null;
    try {
      const result = await dependencies.detail.execute(id, scope.signal);
      if (!isCurrent(scope, activeId) || requestId !== detailRequestId) return false;
      if (result.warehouseId !== activeId) throw new Error('La orden no pertenece al almacén activo.');
      selected = result;
      try {
        const history = await dependencies.receipts.execute(id, scope.signal);
        if (!isCurrent(scope, activeId) || requestId !== detailRequestId) return false;
        if (history.some(receipt => receipt.warehouseId !== activeId)) {
          throw new Error('El historial contiene recepciones de otro almacén.');
        }
        receipts = history;
      } catch (cause) {
        if (!isCurrent(scope, activeId) || requestId !== detailRequestId) return false;
        receipts = [];
        receiptsError = toUserMessage(cause, 'No se pudo cargar el historial de recepciones');
      }
      return true;
    } catch (cause) {
      if (!isCurrent(scope, activeId) || requestId !== detailRequestId) return false;
      selected = null;
      receipts = [];
      error = toUserMessage(cause, 'No se pudo cargar la orden de compra');
      return false;
    } finally {
      scope.release();
      if (requestId === detailRequestId) detailLoading = false;
    }
  }

  async function perform(
    action: (signal: AbortSignal) => Promise<unknown>,
    fallback: string,
    orderId?: number
  ): Promise<boolean> {
    if (saving) return false;
    let activeId: number;
    try {
      activeId = requireActiveWarehouse();
      if (orderId != null && selected?.poId === orderId && selected.warehouseId !== activeId) {
        throw new Error('La orden seleccionada no pertenece al almacén activo.');
      }
      if (orderId != null && selected?.poId !== orderId) {
        throw new Error('La orden seleccionada cambió. Vuelve a abrirla antes de operar.');
      }
    } catch (cause) {
      error = toUserMessage(cause, 'Selecciona un almacén autorizado.');
      return false;
    }
    const scope = warehouseSelection!.beginScopedRequest();
    const requestId = ++mutationRequestId;
    saving = true;
    error = null;
    try {
      await action(scope.signal);
      if (!isCurrent(scope, activeId) || requestId !== mutationRequestId) return false;
      return true;
    } catch (cause) {
      if (!isCurrent(scope, activeId) || requestId !== mutationRequestId) return false;
      error = toUserMessage(cause, fallback);
      return false;
    } finally {
      scope.release();
      if (requestId === mutationRequestId) saving = false;
    }
  }

  async function create(input: CreatePurchaseOrder) {
    try {
      const activeId = requireActiveWarehouse();
      if (input.warehouseId !== activeId) throw new Error('La orden debe crearse en el almacén activo.');
    } catch (cause) {
      error = toUserMessage(cause, 'Selecciona un almacén autorizado.');
      return false;
    }
    const activeId = requireActiveWarehouse();
    return perform(async signal => {
      const created = await dependencies.create.execute(input, signal);
      if (created.warehouseId !== activeId) throw new Error('La orden creada no pertenece al almacén activo.');
    }, 'No se pudo crear la orden');
  }
  async function update(id: number, input: UpdatePurchaseOrder) {
    return perform(signal => dependencies.update.execute(id, input, signal), 'No se pudo actualizar la orden', id);
  }
  async function addLine(id: number, input: AddPurchaseOrderLine) {
    return perform(signal => dependencies.addLine.execute(id, input, signal), 'No se pudo añadir la línea', id);
  }
  async function updateLine(id: number, lineId: number, quantityOrdered: number) {
    return perform(signal => dependencies.updateLine.execute(id, lineId, { quantityOrdered }, signal), 'No se pudo actualizar la cantidad', id);
  }
  async function deleteLine(id: number, lineId: number) {
    return perform(signal => dependencies.deleteLine.execute(id, lineId, signal), 'No se pudo eliminar la línea', id);
  }
  async function lifecycle(id: number, action: 'close' | 'reopen') {
    return perform(
      signal => action === 'close' ? dependencies.close.execute(id, signal) : dependencies.reopen.execute(id, signal),
      'No se pudo cambiar el estado de la orden',
      id
    );
  }

  function setFilter<K extends keyof ListPurchaseOrdersParams>(key: K, value: ListPurchaseOrdersParams[K]) {
    filters = { ...filters, [key]: value, page: 1 };
  }
  function setPage(nextPage: number) { filters = { ...filters, page: nextPage }; }
  function clearSelected() { clearDetail(); }

  return {
    get rows() { return page.items; }, get pagination() { return page; },
    get selected() { return selected; }, get receipts() { return receipts; },
    get loading() { return listLoading || detailLoading; }, get saving() { return saving; },
    get error() { return error; }, get receiptsError() { return receiptsError; },
    get filters() { return filters; }, setFilter, setPage, load, detail, create,
    update, addLine, updateLine, deleteLine, lifecycle, clearSelected
  };
}
