import { Component, inject, OnInit, signal } from '@angular/core';
import { AfterViewInit, ViewChild } from '@angular/core';

import { MatPaginator, MatPaginatorModule } from '@angular/material/paginator';
import { MatSort, MatSortModule } from '@angular/material/sort';
import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { ClienteService } from '../../../cliente/cliente-service';

import { MatIcon } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { ClienteListItemResponse } from '../../../cliente/models/response/cliente-list-item-response';


@Component({
  selector: 'app-selector-cliente',
  imports: [
    MatFormFieldModule, 
    MatInputModule, 
    MatTableModule, 
    MatSortModule, 
    MatPaginatorModule,
    MatIcon,
    MatButtonModule,
    MatDialogModule],
  templateUrl: './selector-cliente.html',
  styleUrl: './selector-cliente.scss',
})
export class SelectorCliente implements AfterViewInit, OnInit{
  
  private clienteService = inject(ClienteService);
  
  listaClientes = signal<ClienteListItemResponse[]>([]);
  dataSource = new MatTableDataSource<ClienteListItemResponse>();

  private dialogRef = inject(MatDialogRef<SelectorCliente>);
  private data = inject<{ id: number }>(MAT_DIALOG_DATA);

  columnas: string[] = ['id', 'nombre', 'tipo_doc', 'numero_doc'];

  ngOnInit(){
    this.listarClientes();
  }

  listarClientes(){
    this.clienteService.listarClientes().subscribe({
      next: (response) => {
        this.listaClientes.set(response);
        this.dataSource.data = response;
        console.log("Lista: ", response);
      },
      error: (error) => {
        console.log("Error recibido: ", error.error?.message);
      }
    })
  }

  @ViewChild(MatPaginator)
  paginator!: MatPaginator;

  @ViewChild(MatSort)
  sort!: MatSort;

  ngAfterViewInit() {
    this.dataSource.paginator = this.paginator;
    this.dataSource.sort = this.sort;
  }

  filtrar(event: Event){
    const valor = (event.target as HTMLInputElement).value;
    this.dataSource.filter = valor.trim().toLowerCase();
  }
  
  cerrar(){
    this.dialogRef.close();
  }

  enviarCliente(cliente: ClienteListItemResponse){
    this.dialogRef.close({
      id: cliente.id,
      numero_doc: cliente.numero_doc
    });
  }

}
