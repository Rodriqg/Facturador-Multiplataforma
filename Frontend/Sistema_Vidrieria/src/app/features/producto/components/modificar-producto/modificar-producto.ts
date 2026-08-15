import { Component, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { ProductoResponse } from '../../models/response/producto-response';
import { UnidadMedida } from '../../models/unidad-medida.model';
import { MatInputModule } from '@angular/material/input';
import { ProductoPatchRequest } from '../../models/request/producto-patch-request';
import { ProductoService } from '../../producto-service';

@Component({
  selector: 'app-modificar-producto',
  imports: [
    MatFormFieldModule, MatButtonModule, MatIconModule, MatDialogModule,
    FormsModule,
    ReactiveFormsModule, MatInputModule

  ],
  templateUrl: './modificar-producto.html',
  styleUrl: './modificar-producto.scss',
})
export class ModificarProducto {
  
  private fb = inject(FormBuilder);
  private productoService = inject(ProductoService);

  readonly dialogRef = inject(MatDialogRef<ModificarProducto>);
  data = inject<ProductoResponse>(MAT_DIALOG_DATA);

  modProductoForm = this.fb.group({
    nombre : this.fb.nonNullable.control<string>({value: this.data.nombre, disabled: true}),
    unidad_medida: this.fb.nonNullable.control<UnidadMedida>({value: this.data.unidad_medida, disabled: true}),
    precio_unidad_con_igv: this.fb.nonNullable.control<number>(this.data.precio_unidad_con_igv, [Validators.required, Validators.min(0)]),
    descripcion: this.fb.nonNullable.control<string>({value:this.data.descripcion, disabled: true})    
  })

  //Modificar Producto
  modificarProducto(){
    const form = this.modProductoForm.getRawValue();
    const patchProducto: ProductoPatchRequest = { precio_unidad_con_igv : form.precio_unidad_con_igv};
    this.productoService.modificarProducto(this.data.id, patchProducto).subscribe({
      next: (response) => {
        console.log("Response: ", response);
        this.dialogRef.close(true);
      },
      error: (error) => {
        console.log("Error: ", error);
        
      }
    })
  }

}
