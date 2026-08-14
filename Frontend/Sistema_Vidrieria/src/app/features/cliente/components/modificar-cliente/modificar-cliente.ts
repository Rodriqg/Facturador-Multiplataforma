import { Component, inject } from '@angular/core';

import { MatDialogModule, MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';

import { ClienteListItemResponse } from '../../models/response/cliente-list-item-response';
import { FormBuilder, FormsModule, ReactiveFormsModule } from "@angular/forms";
import { ClienteResponse } from '../../models/response/cliente-response';
import { ClientePatchRequest } from '../../models/request/cliente-patch-request';
import { ClienteService } from '../../cliente-service';

@Component({
  selector: 'app-modificar-cliente',
  imports: [
    MatDialogModule,
    MatIcon,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    FormsModule,
    ReactiveFormsModule
],
  templateUrl: './modificar-cliente.html',
  styleUrl: './modificar-cliente.scss',
})
export class ModificarCliente {

  private fb = inject(FormBuilder);
  readonly dialogRef = inject(MatDialogRef<ModificarCliente>);
  data = inject<ClienteResponse>(MAT_DIALOG_DATA);
  private clienteService = inject(ClienteService);

  modClienteForm = this.fb.group({
    nombre: [{value: this.data.nombre, disabled: true}],
    tipo_documento: [{value: this.data.tipo_doc, disabled: true}],
    numero_doc: [{value: this.data.numero_doc, disabled: true}],
    telefono: this.fb.nonNullable.control(this.data?.telefono),
    direccion: this.fb.nonNullable.control(this.data?.direccion),
    correo: this.fb.nonNullable.control(this.data?.correo)
  })

  modificarCliente(){
    if(this.modClienteForm.invalid){
      return;
    }
    const form = this.modClienteForm.getRawValue();
    const patchRequest: ClientePatchRequest = {
      telefono : form.telefono,
      direccion: form.direccion,
      correo: form.correo
    }
    this.clienteService.modificarInfoCliente(this.data.id, patchRequest).subscribe({
      next: (response) => {
        console.log("Respuesta: ", response);
        this.dialogRef.close();
      },
      error: (error) => {
        console.log('Error: ', error.error?.message);
      }
    })
  }

}
