import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environment/environment';
import { ComprobanteListItemResponse } from './models/response/comprobante-list-item-response';
import { ComprobanteRequest } from './models/request/comprobante-request';
import { ComprobanteCreadoResponse } from './models/response/comprobante-creado-response';
import { PreviewVentaRequest } from './models/request/preview-venta-request';
import { PreviewComprobanteResponse } from './models/response/preview-comprobante-response';
import { ComprobanteResponse } from './models/response/comprobante-response';
import { ComprobantePatchRequest } from './models/request/comprobante-patch-request';
import { SimpleResponse } from '../../shared/models/simple-response';
import { CuotaPatchRequest } from './models/request/cuota-patch-request';

@Injectable({
    providedIn: 'root'
})
export class FacturacionService {
    private baseUrl =  `${environment.url}/facturacion`;
    constructor(private http: HttpClient) {}

    //POST CREAR COMPROBANTE
    crearComprobante(request: ComprobanteRequest): Observable<ComprobanteCreadoResponse>{
        return this.http.post<ComprobanteCreadoResponse>(`${this.baseUrl}/comprobante`, request);
    }

    //POST REVIEW CALCULO COMPROBANTE
    previewComprobante(request: PreviewVentaRequest): Observable<PreviewComprobanteResponse>{
        return this.http.post<PreviewComprobanteResponse>(`${this.baseUrl}/calcular`, request);
    }

    //GET LISTAR COMPROBANTES
    listarComprobantes(inicio: string, fin: string): Observable<ComprobanteListItemResponse[]>{
        return this.http.get<ComprobanteListItemResponse[]>(`${this.baseUrl}/comprobantes`, {
            params: { inicio, fin }
        });
    }

    //GET COMPROBANTE
    infoComprobante(id: number): Observable<ComprobanteResponse>{
        return this.http.get<ComprobanteResponse>(`${this.baseUrl}/comprobante/${id}`);
    }

    //PATCH CAMBIAR ESTADO DE COMPROBANTE
    anularComprobante(id:number, request: ComprobantePatchRequest): Observable<SimpleResponse>{
        return this.http.patch<SimpleResponse>(`${this.baseUrl}/comprobante/${id}/estado`, request);
    }

    //PATCH CAMBIAR ESTADO CUOTA
    registrarPagoCuota(idComprobante:number, idCuota:number, request: CuotaPatchRequest): Observable<SimpleResponse>{
        return this.http.patch<SimpleResponse>(`${this.baseUrl}/comprobante/${idComprobante}/cuota/${idCuota}/pagar`, request);
    }
}
