import { EstadoComprobante } from "../estado-comprobante.model";

export interface ComprobantePatchRequest {
    estado: EstadoComprobante;
}