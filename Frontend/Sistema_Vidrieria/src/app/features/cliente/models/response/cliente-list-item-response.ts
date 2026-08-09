import { TipoDoc } from "../tipo-doc.model";

export interface ClienteListItemResponse {
    id: number;
    nombre: string;
    tipo_doc: TipoDoc;
    numero_doc: string;
}