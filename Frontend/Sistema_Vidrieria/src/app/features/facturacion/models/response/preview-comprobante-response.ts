import { PreviewDetalleComprobanteItemResponse } from "./preview-detalle-comprobante-item-response";

export interface PreviewComprobanteResponse {
    subtotal: number;
    igv: number;
    total: number;
    items: PreviewDetalleComprobanteItemResponse[];
}