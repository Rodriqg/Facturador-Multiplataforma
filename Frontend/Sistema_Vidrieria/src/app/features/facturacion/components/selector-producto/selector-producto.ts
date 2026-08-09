import { Component, OnInit, signal, inject, ViewChild } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { ProductoService } from '../../../producto/producto-service';
import { ProductoListItemResponse } from '../../../producto/models/response/producto-list-item-response';
import { DecimalPipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginator, MatPaginatorModule } from '@angular/material/paginator';
import { MatSort, MatSortModule } from '@angular/material/sort';

@Component({
  selector: 'app-selector-producto',
  imports: [MatDialogModule, 
    MatFormFieldModule, 
    MatTableModule, 
    DecimalPipe, 
    MatButtonModule,
    MatSortModule,
    MatInputModule,
    MatPaginatorModule,
    MatIconModule
  ],
  templateUrl: './selector-producto.html',
  styleUrl: './selector-producto.scss',
})
export class SelectorProducto implements OnInit{

  private productoService = inject(ProductoService);
  private data = inject<{ id: number }>(MAT_DIALOG_DATA);

  displayedColumns: string[] = ['id', 'nombre', 'unidad_medida', 'precio'];
  listaProductos = signal<ProductoListItemResponse[]>([]);
  dataSource = new MatTableDataSource<any>([]);

  ngOnInit(){
    this.listarProductos();
  }

  listarProductos(){
    this.productoService.listarProductos().subscribe({
      next: (response) => {
        this.listaProductos.set(response);
        this.dataSource.data = response;
      },
      error: (error) => {
        console.log("Error: ", error.error?.message);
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

    if (this.dataSource.paginator) {
      this.dataSource.paginator.firstPage();
    }
  }

  private dialogRef = inject(MatDialogRef<SelectorProducto>);

  // Cierra sin devolver nada
  cerrar() {
    this.dialogRef.close();
  }

  seleccionarProducto(producto: ProductoListItemResponse){
    console.log("producto: ", producto);
    this.dialogRef.close({
      id: producto.id,
      nombre: producto.nombre,
      unidad_medida: producto.unidad_medida,
      precio_unidad_con_igv: producto.precio_unidad_con_igv
    });
  }

}
