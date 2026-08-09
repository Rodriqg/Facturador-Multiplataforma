import { ModoPrecio } from "../modo-precio.model";

export interface DetalleComprobanteItemRequest{
    producto_id: number;
    cantidad: number;
    modo_precio: ModoPrecio;
    precio_con_igv: number;
    cantidad_medida?: number | null;
    ancho_cm?: number | null;
    alto_cm?: number | null;
    info_extra?: string | null;
}