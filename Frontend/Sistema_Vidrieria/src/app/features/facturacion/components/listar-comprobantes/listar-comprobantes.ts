import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';


import { FormsModule } from '@angular/forms';

import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule, MatTableDataSource } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatDialog } from '@angular/material/dialog';

import { FacturacionService } from '../../facturacion-service';
import { ComprobanteListItemResponse } from '../../models/response/comprobante-list-item-response';
import { formatDateTime } from '../../../../shared/functions/format-date-time';
import { VerComprobante } from '../ver-comprobante/ver-comprobante';
import { CrearComprobante } from '../crear-comprobante/crear-comprobante';

@Component({
  standalone: true,
  selector: 'app-listar-comprobantes',
  imports: [
    FormsModule, DatePipe,
    MatFormFieldModule, 
    MatInputModule, MatDatepickerModule, MatButtonModule,
    MatTableModule, 
    MatPaginatorModule,
    // MatCardModule, 
  ],
  templateUrl: './listar-comprobantes.html',
  styleUrl: './listar-comprobantes.scss',
})
export class ListarComprobantes{

  private facturacionService = inject(FacturacionService);

  listaComprobantes = signal<ComprobanteListItemResponse[]>([]);
  columnas: string[] = ['id', 'tipoComprobante', 'fechaCreacion',  'cliente', 'total', 'estado'];
  //Fechas de búsqueda
  inicio: Date | null = null;
  fin: Date | null = null;
  //Paginación
  pageSize = signal(5);
  pageIndex = signal(0);

  //GET
  listarComprobantes(){
    if (!this.inicio || !this.fin) {
      return;
    }
    const finAjustado = new Date(this.fin);
    finAjustado.setHours(23, 59, 59, 999);
    this.facturacionService.listarComprobantes(formatDateTime(this.inicio), formatDateTime(this.fin)).subscribe({
      next: (response) =>{
        this.listaComprobantes.set(response);
        this.pageIndex.set(0);
        console.log("llegaron la lista: ", response);
      },
      error: (error) => {
        console.log("Error recibido: ", error.error?.mensaje);
      }
    })
  }

  //Paginación
  comprobantesPaginados = computed(() => {
    const indiceInicio = this.pageIndex() * this.pageSize();
    const indiceFin = indiceInicio + this.pageSize();
    return this.listaComprobantes().slice(indiceInicio, indiceFin);
  });

  cambiarPagina(event: PageEvent) {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

  private dialog = inject(MatDialog);

  abrirDetalle(id: number) {
    const dialogRef = this.dialog.open(VerComprobante, {
        data: { id },
        width: '600px',
        autoFocus: false
    });
    dialogRef.afterClosed().subscribe(resultado => {
      if(resultado?.actualizado) {
        this.listaComprobantes.update(lista =>
        lista.map(comp =>
          comp.id === resultado.id
            ? { ...comp, estado: resultado.estado }
            : comp
        )
      );
        console.log("Se actualizó la lista");
      }
    })

  }

  abrirCrearComponente(){
    const dialogRef = this.dialog.open(CrearComprobante, {
      width: '400px',
      autoFocus: false
    });
  }
}