import { Component, inject, OnInit } from '@angular/core';
import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { ProductoListItemResponse } from '../../models/response/producto-list-item-response';
import { ProductoService } from '../../producto-service';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';

import { MatDialog } from '@angular/material/dialog';
import { RegistrarProducto } from '../registrar-producto/registrar-producto';
import { ProductoResponse } from '../../models/response/producto-response';
import { ModificarProducto } from '../modificar-producto/modificar-producto';



@Component({
  selector: 'app-listar-productos',
  imports: [
    MatTableModule, MatFormFieldModule, MatInputModule,
    MatButtonModule, MatIconModule, MatMenuModule
],
  templateUrl: './listar-productos.html',
  styleUrl: './listar-productos.scss',
})
export class ListarProductos implements OnInit{

  displayedColumns: string[] = ['id', 'nombre', 'unidad_medida', 'precio', 'opciones'];
  dataSource = new MatTableDataSource<ProductoListItemResponse>();

  productoService = inject(ProductoService);

  // this.dataSource.data = response; 

  ngOnInit(){
    this.listarProductos();
  }

  listarProductos(){
    this.productoService.listarProductos().subscribe({
      next: (response) => {
        this.dataSource.data = response;
      },
      error: (error) => {
        console.log("Error: ", error);
      }
    });
  }

  //Filtros
  applyFilter(event: Event) {
    const filterValue = (event.target as HTMLInputElement).value;
    this.dataSource.filter = filterValue.trim().toLowerCase();
  }

  readonly dialog = inject(MatDialog);
  //Registrar Producto
  registrarProducto(){
    const dialogRef = this.dialog.open(RegistrarProducto, {
      autoFocus: false,
      disableClose: true,
      width: '700px'
    });
    dialogRef.afterClosed().subscribe(creado => {
      if(creado){
        this.listarProductos();
      }
    })
  }

  //Modificar Producto
  modificarProducto(id: number){
    
    this.productoService.infoProducto(id).subscribe({
      next: (response) => {
        const producto: ProductoResponse = response;
        const dialogRef = this.dialog.open(ModificarProducto, {
          autoFocus: false,
          disableClose: true,
          width: '700px',
          data: producto
        });
        dialogRef.afterClosed().subscribe(creado => {
          if(creado){
            this.listarProductos();
          }
        })    
      }
    })


  }

}
