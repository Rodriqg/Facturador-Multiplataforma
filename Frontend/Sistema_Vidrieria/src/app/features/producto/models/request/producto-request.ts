import { UnidadMedida } from "../unidad-medida.model";

export interface ProductoRequest {
    nombre: string;
    unidad_medida: UnidadMedida;
    precio_unidad_con_igv: number;
    descripcion: string;
}