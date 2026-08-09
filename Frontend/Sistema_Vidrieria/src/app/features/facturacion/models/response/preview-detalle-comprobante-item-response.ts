export interface PreviewDetalleComprobanteItemResponse {
    producto_id: number;
    cantidad: number;
    area_pies2?: number | null;
    cantidad_medida?: number | null;
    precio_unitario_sin_igv: number;
    subtotal_item_sin_igv: number;
    subtotal_item_con_igv: number;
    descripcion: string;
}