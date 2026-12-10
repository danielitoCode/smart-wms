import type {
  AddPurchaseOrderLine, CreatePurchaseOrder, ListPurchaseOrdersParams,
  PurchaseOrder, PurchaseOrderPage, PurchaseOrderReceipt, UpdatePurchaseOrder,
  UpdatePurchaseOrderLine
} from '../entity/PurchaseOrder';

export interface PurchaseOrdersRepository {
  list(params?: ListPurchaseOrdersParams, signal?: AbortSignal): Promise<PurchaseOrderPage>;
  detail(id: number, signal?: AbortSignal): Promise<PurchaseOrder>;
  create(input: CreatePurchaseOrder, signal?: AbortSignal): Promise<PurchaseOrder>;
  update(id: number, input: UpdatePurchaseOrder, signal?: AbortSignal): Promise<void>;
  addLine(id: number, input: AddPurchaseOrderLine, signal?: AbortSignal): Promise<void>;
  updateLine(id: number, lineId: number, input: UpdatePurchaseOrderLine, signal?: AbortSignal): Promise<void>;
  deleteLine(id: number, lineId: number, signal?: AbortSignal): Promise<void>;
  listReceipts(id: number, signal?: AbortSignal): Promise<PurchaseOrderReceipt[]>;
  close(id: number, signal?: AbortSignal): Promise<void>;
  reopen(id: number, signal?: AbortSignal): Promise<void>;
}
