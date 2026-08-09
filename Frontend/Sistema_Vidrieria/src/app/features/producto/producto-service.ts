import { Injectable } from '@angular/core';
import { environment } from '../../../environment/environment';
import { HttpClient } from '@angular/common/http';
import { ProductoRequest } from './models/request/producto-request';
import { Observable } from 'rxjs';
import { SimpleResponse } from '../../shared/models/simple-response';
import { ProductoListItemResponse } from './models/response/producto-list-item-response';
import { ProductoResponse } from './models/response/producto-response';
import { ProductoPatchRequest } from './models/request/producto-patch-request';

@Injectable({
    providedIn: 'root'
})
export class ProductoService {
    private urlBase = `${environment.url}/productos`;
    constructor(private http: HttpClient) {}

    //POST INGRESAR NUEVO PRODUCTO
    registrarProducto(request: ProductoRequest): Observable<SimpleResponse>{
        return this.http.post<SimpleResponse>(`${this.urlBase}`, request);
    }

    //GET LISTAR PRODUCTOS
    listarProductos(): Observable<ProductoListItemResponse[]>{
        return this.http.get<ProductoListItemResponse[]>(`${this.urlBase}`);
    }

    //GET INFORMACIÓN PRODUCTO
    infoProducto(id: number): Observable<ProductoResponse>{
        return this.http.get<ProductoResponse>(`${this.urlBase}/${id}`);
    }

    //PATCH MODIFICAR INFO PRODUCTO
    modificarProducto(id: number, request: ProductoPatchRequest): Observable<SimpleResponse>{
        return this.http.patch<SimpleResponse>(`${this.urlBase}/${id}`, request);
    }

}
