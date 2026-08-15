import { Component, inject } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { UnidadMedida } from '../../models/unidad-medida.model';
import { MatSelectModule } from '@angular/material/select';
import { ProductoRequest } from '../../models/request/producto-request';
import { ProductoService } from '../../producto-service';

@Component({
  selector: 'app-registrar-producto',
  imports: [
    MatDialogModule,
    MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule,
    ReactiveFormsModule, MatSelectModule
],
  templateUrl: './registrar-producto.html',
  styleUrl: './registrar-producto.scss',
})
export class RegistrarProducto {
  readonly dialogRef = inject(MatDialogRef<RegistrarProducto>);

  private fb = inject(FormBuilder);
  private productoService = inject(ProductoService);

  productoForm = this.fb.group({
    nombre : this.fb.nonNullable.control<string>('', Validators.required),
    unidad_medida: this.fb.nonNullable.control<UnidadMedida>('UNIDAD', Validators.required),
    precio_unidad_con_igv: this.fb.nonNullable.control<number>(0, Validators.required),
    descripcion: this.fb.nonNullable.control<string>('')
  });

  tiposDoc: UnidadMedida[] = ['UNIDAD', 'METRO', 'PIE2'];

  registrarProducto(){
    if(this.productoForm.invalid){
      return;
    }
    const form = this.productoForm.getRawValue();
    const productoRequest: ProductoRequest = {
      nombre: form.nombre,
      unidad_medida: form.unidad_medida,
      precio_unidad_con_igv: form.precio_unidad_con_igv,
      descripcion: form?.descripcion
    }
    console.log("Producto: ", productoRequest);
    this.productoService.registrarProducto(productoRequest).subscribe({
      next: (response) => {
        console.log("Respuesta: ", response);
        this.dialogRef.close(true);
      },
      error: (error) => {
        console.log("Error: ", error);
      }
    })
  }

}
