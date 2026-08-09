import { TipoDoc } from "../tipo-doc.model";

export interface ClienteRequest {
    nombre: string;
    tipo_doc: TipoDoc;
    numero_doc: string;
    telefono?: string;
    direccion?: string;
    correo?: string;
}