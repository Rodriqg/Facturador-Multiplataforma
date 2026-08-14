import { Component, inject } from '@angular/core';

import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';

import { FormBuilder, Validators, ReactiveFormsModule } from '@angular/forms';
import { TipoDoc } from '../../models/tipo-doc.model';
import { ClienteService } from '../../cliente-service';
import { ClienteRequest } from '../../models/request/cliente-request';

@Component({
  selector: 'app-crear-cliente',
  imports: [MatDialogModule, 
    MatIcon, MatButtonModule, 
    ReactiveFormsModule,
    MatFormFieldModule, MatInputModule, MatSelectModule
  ],
  templateUrl: './crear-cliente.html',
  styleUrl: './crear-cliente.scss',
})
export class CrearCliente {

  private fb = inject(FormBuilder);
  private clienteService = inject(ClienteService);

  readonly dialogRef = inject(MatDialogRef<CrearCliente>);

  clienteForm = this.fb.group({
    nombre: this.fb.nonNullable.control('', Validators.required),
    tipo_documento: this.fb.nonNullable.control<TipoDoc>('DNI', Validators.required),
    numero_doc: this.fb.nonNullable.control('', Validators.required),
    telefono: this.fb.nonNullable.control(''),
    direccion: this.fb.nonNullable.control(''),
    correo: this.fb.nonNullable.control('')
  })

  tiposDoc: TipoDoc[] = ['DNI', 'RUC'];

  constructor(){
    this.clienteForm.get('tipo_documento')?.valueChanges.subscribe(tipo => {
      const numeroDoc = this.clienteForm.get('numero_doc');
      if(tipo === 'DNI'){
        numeroDoc?.setValidators([
          Validators.required,
          Validators.pattern(/^\d{8}$/)
        ])
      } else if (tipo === 'RUC'){
        numeroDoc?.setValidators([
          Validators.required,
          Validators.pattern(/^\d{11}$/)
        ])
      }
      numeroDoc?.updateValueAndValidity();
    })
  }


  registrarCliente(){
    if(this.clienteForm.invalid){
      return;
    }
    const form = this.clienteForm.getRawValue();
    const clienteRequest: ClienteRequest = {
      nombre: form.nombre,
      tipo_doc: form.tipo_documento,
      numero_doc: form.numero_doc,
      telefono: form.telefono,
      direccion: form.telefono,
      correo: form.correo
    }

    this.clienteService.crearCliente(clienteRequest).subscribe({
      next: (response) => {
        console.log('Respuesta: ', response);
        this.dialogRef.close(true);
        
      },
      error: (error) => {
        console.log('Error: ', error.error?.message);
      }
    })
  }
  

}
