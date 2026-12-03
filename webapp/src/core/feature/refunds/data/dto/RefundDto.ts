import type { PageMetadataDto } from '../../../../infrastructure/api/dto/PageMetadataDto';

export type RefundHeaderDto = {
  so_id: number;
  so_number: string;
  so_barcode?: string | null;
  customer_name: string | null;
  customer_phone?: string | null;
  customer_email?: string | null;
  customer_address?: string | null;
  status: 'SHIPPED' | 'CANCELLED';
  priority?: number;
  warehouse_id?: number;
  ship_method?: string | null;
  ship_address?: string | null;
  ship_by_date?: string | null;
  created_at: string | null;
  order_total: string | number | null;
  memo?: string | null;
  order_origin?: string | null;
  source_system?: string | null;
  carrier?: string | null;
  tracking_number?: string | null;
  order_type: 'refund';
  parent_so_id: number | null;
  parent_so_number: string | null;
};

export type RefundLineDto = {
  so_line_id: number;
  line_number: number;
  item_id: number;
  sku: string;
  item_name: string;
  quantity_ordered: number;
  quantity_allocated?: number;
  quantity_picked?: number;
  quantity_packed?: number;
  quantity_shipped?: number;
  quantity_received?: number;
  status: string;
};

export type RefundListDto = PageMetadataDto & {
  sales_orders: RefundHeaderDto[];
};

export type RefundDetailDto = {
  sales_order: RefundHeaderDto;
  lines: RefundLineDto[];
};

export type RefundRelatedRecordDto = {
  so_id: number;
  so_number: string;
  order_type: string | null;
  status: string;
  parent_so_id: number | null;
  order_total: string | number | null;
  is_voided: boolean;
  created_at: string | null;
  is_current: boolean;
  depth: number;
};

export type RefundRelatedDto = {
  so_id: number;
  related_count: number;
  records: RefundRelatedRecordDto[];
};
