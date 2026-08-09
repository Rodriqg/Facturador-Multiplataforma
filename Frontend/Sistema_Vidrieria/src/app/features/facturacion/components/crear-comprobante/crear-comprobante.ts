import { Component, inject, signal } from '@angular/core';

import { MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule  } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatIconModule } from '@angular/material/icon';
import { MatDialog } from '@angular/material/dialog';


import {FormBuilder, FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators} from '@angular/forms';
import { CrearDetalleComprobante } from '../crear-detalle-comprobante/crear-detalle-comprobante';
import { SelectorCliente } from '../selector-cliente/selector-cliente';


@Component({
  selector: 'app-crear-comprobante',
  imports: [ 
    MatDialogModule, 
    MatButtonModule, 
    MatFormFieldModule, 
    MatSelectModule, 
    MatCheckboxModule,
    ReactiveFormsModule,
    MatInputModule,
    MatIconModule],
  templateUrl: './crear-comprobante.html',
  styleUrl: './crear-comprobante.scss',
})
export class CrearComprobante {

  private fb = inject(FormBuilder);

  formComprobante: FormGroup = this.fb.group({
    tipo_documento: ['', Validators.required],
    tipo_pago: ['', Validators.required],
    es_detraccion: [false],
    cliente_id: ['', Validators.required],
    tipo_documento_cliente: ['', Validators.required],
    cuotas: [1, Validators.required]
  })

  constructor() {
    this.formComprobante.get('tipo_documento')?.valueChanges.subscribe(() => {
      this.formComprobante.patchValue({
        tipo_documento_cliente: '',
        cliente_id: '',
        tipo_pago: '',
        cuotas: 1
      });
      this.numeroDocumentoCliente.set('');
    });

    this.formComprobante.get('tipo_pago')?.valueChanges.subscribe(() => {
      this.formComprobante.patchValue({
        cuotas: 1
      });
    });
  }
  
  numeroDocumentoCliente = signal('');

  private dialog = inject(MatDialog);

  continuar(){
    this.dialog.open(CrearDetalleComprobante, {
      data: this.formComprobante.getRawValue(),
      width: '900px'
    })
  }

  buscarCliente(){
    const dialogRef = this.dialog.open(SelectorCliente, {
      width: '900px'
    });

    dialogRef.afterClosed().subscribe(cliente => {
      if(cliente) {
        this.formComprobante.patchValue({
          cliente_id: cliente.id
        });
        this.numeroDocumentoCliente.set(cliente.numero_doc);      
      }else      
      console.log('Cancelado');
    }); 
  }






}
