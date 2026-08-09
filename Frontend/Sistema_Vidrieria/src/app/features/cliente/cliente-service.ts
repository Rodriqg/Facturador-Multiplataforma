import { Injectable, SimpleChange } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environment/environment';
import { ClienteRequest } from './models/request/cliente-request';
import { Observable } from 'rxjs';
import { SimpleResponse } from '../../shared/models/simple-response';
import { ClienteListItemResponse } from './models/response/cliente-list-item-response';
import { ClienteResponse } from './models/response/cliente-response';
import { ClientePatchRequest } from './models/request/cliente-patch-request';

@Injectable({
    providedIn: 'root'
})
export class ClienteService {
    private urlBase = `${environment.url}/clientes`
    constructor(private http: HttpClient) {}

    //POST CREAR CLIENTE
    crearCliente(request: ClienteRequest): Observable<SimpleResponse>{
        return this.http.post<SimpleResponse>(`${this.urlBase}`, request);
    }

    //GET LISTAR CLIENTES
    listarClientes(): Observable<ClienteListItemResponse[]>{
        return this.http.get<ClienteListItemResponse[]>(`${this.urlBase}`);
    }

    //GET INFORMACIÓN CLIENTE
    infoCliente(numero_doc: string): Observable<ClienteResponse>{
        return this.http.get<ClienteResponse>(`${this.urlBase}/${numero_doc}`);
    }

    //PATCH MODIFICAR INFORMACIÓN CLIENTE
    modificarInfoCliente(id: number, request: ClientePatchRequest): Observable<SimpleResponse>{
        return this.http.patch<SimpleResponse>(`${this.urlBase}/${id}`, request);
    }

}
