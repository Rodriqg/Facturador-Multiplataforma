import { EstadoComprobante } from "../estado-comprobante.model";
import { TipoDocumento } from "../tipo-documento.model";
import { CuotaResponse } from "./cuota-response";
import { DetalleComprobanteItemResponse } from "./detalle-comprobante-item-response";

export interface ComprobanteResponse {
    id: number;
    tipo_documento: TipoDocumento;
    fecha_creacion: string;
    fecha_pago?: string | null;
    total: number;
    estado: EstadoComprobante;
    cliente_nombre: string;
    telefono?: string | null;
    correo?: string | null;
    items: DetalleComprobanteItemResponse[];
    cuotas: CuotaResponse[];
}
