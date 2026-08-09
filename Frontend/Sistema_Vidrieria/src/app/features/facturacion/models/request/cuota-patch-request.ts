import { MetodoPago } from "../metodo-pago.model";

export interface CuotaPatchRequest {
    metodo_pago: MetodoPago;
}