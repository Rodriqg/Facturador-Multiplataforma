import { Component, inject, OnInit, AfterViewInit, ViewChild } from '@angular/core';

import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { MatPaginator, MatPaginatorModule } from '@angular/material/paginator';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';

import { ClienteService } from '../../cliente-service';
import { ClienteListItemResponse } from '../../models/response/cliente-list-item-response';
import { MatDialog } from '@angular/material/dialog';
import { CrearCliente } from '../crear-cliente/crear-cliente';
import { ModificarCliente } from '../modificar-cliente/modificar-cliente';
import { ClienteResponse } from '../../models/response/cliente-response';
import { Observable } from 'rxjs';

@Component({
  selector: 'app-listar-clientes',
  imports: [ MatTableModule,
            MatPaginatorModule,
            MatInputModule,
            MatFormFieldModule,
            MatButtonModule,
            MatIconModule,
            MatMenuModule
   ],
  templateUrl: './listar-clientes.html',
  styleUrl: './listar-clientes.scss',
})
export class ListarClientes implements OnInit, AfterViewInit{
  
  private clienteService = inject(ClienteService);

  displayedColumns: string[] = ['id', 'nombre', 'tipodoc', 'numerodoc', 'options'];
  // dataSource = signal<ClienteListItemResponse[]>([]);
  dataSource = new MatTableDataSource<ClienteListItemResponse>();

  ngOnInit(){
    this.listarClientes();
  }

  listarClientes(){
    this.clienteService.listarClientes().subscribe({
      next:(response) =>{
        // this.dataSource.set(response);
        this.dataSource.data = response;
        console.log("Datos recibidos: ", response);
      },
      error:(error) =>{
        console.log("Error: ", error.error?.message);
      }
    })
  }

  //Paginator
  @ViewChild(MatPaginator) paginator!: MatPaginator;

  ngAfterViewInit() {
    this.dataSource.paginator = this.paginator;
  }

  //Filtro
  applyFilter(event: Event) {
    const filterValue = (event.target as HTMLInputElement).value;
    this.dataSource.filter = filterValue.trim().toLowerCase();
  }

  //Instanciador MatDialog
  readonly dialog = inject(MatDialog);
  //Crear Cliente

  public openCrearCliente(){
    const dialogRef = this.dialog.open(CrearCliente, {
      autoFocus: false,
      disableClose: true,
      width: '500px'
    });
  }

  //Modificar Cliente
  public modificarCliente(cliente: ClienteListItemResponse){
    this.clienteService.infoCliente(cliente.numero_doc).subscribe({
      next: (cliente) => {
        const dialogRef = this.dialog.open(ModificarCliente, {
          autoFocus: false,
          disableClose: true,
          width: '700px',
          data: cliente
        });

        dialogRef.afterClosed().subscribe(creado => {
          if (creado) this.listarClientes();
        })
      }
    })
  }

}
