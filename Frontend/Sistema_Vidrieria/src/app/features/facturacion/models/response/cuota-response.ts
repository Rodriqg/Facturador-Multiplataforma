import { EstadoCuota } from "../estado-cuota.model";
import { MetodoPago } from "../metodo-pago.model";

export interface CuotaResponse{
    id: number;
    monto: number;
    fecha_vencimiento: string;
    estado: EstadoCuota;
    fecha_pago: string;
    metodo_pago: MetodoPago;
}