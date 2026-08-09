import { TipoDocumento } from "../tipo-documento.model";
import { TipoPago } from "../tipo-pago.model";
import { CuotaRequest } from "./cuota-request";
import { DetalleComprobanteItemRequest } from "./detalle-comprobante-item-request";

export interface ComprobanteRequest {
    tipo_documento: TipoDocumento;
    tipo_pago: TipoPago;
    es_detraccion: boolean;
    cliente_id: number;
    items: DetalleComprobanteItemRequest[];
    cuotas?: CuotaRequest[];
}