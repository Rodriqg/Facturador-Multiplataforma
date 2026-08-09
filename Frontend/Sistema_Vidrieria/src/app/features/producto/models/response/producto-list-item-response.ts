import { UnidadMedida } from "../unidad-medida.model";

export interface ProductoListItemResponse {
    id: number;
    nombre: string;
    unidad_medida: UnidadMedida;
    precio_unidad_con_igv: number;
}