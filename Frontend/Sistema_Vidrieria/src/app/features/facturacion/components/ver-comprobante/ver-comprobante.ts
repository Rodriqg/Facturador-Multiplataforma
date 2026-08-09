import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';

import { MAT_DIALOG_DATA, MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

import { FacturacionService } from '../../facturacion-service';
import { ComprobanteResponse } from '../../models/response/comprobante-response';
import { MatFormFieldModule } from "@angular/material/form-field";
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { ComprobantePatchRequest } from '../../models/request/comprobante-patch-request';
import { ModalPagarCuota } from '../modal-pagar-cuota/modal-pagar-cuota';
import { CuotaResponse } from '../../models/response/cuota-response';


@Component({
  standalone: true,
  selector: 'app-ver-comprobante',
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatFormFieldModule, 
    DatePipe, DecimalPipe],
  templateUrl: './ver-comprobante.html',
  styleUrl: './ver-comprobante.scss',
})
export class VerComprobante {

  private facturacionService = inject(FacturacionService);

  private dialogRef = inject(MatDialogRef<VerComprobante>);
  private data = inject<{ id: number }>(MAT_DIALOG_DATA);

  comprobante = signal<ComprobanteResponse | null>(null);
  private anular: ComprobantePatchRequest = { estado: 'ANULADA' };

  constructor() {
    this.cargarComprobante();
  }

  private cargarComprobante(){
    this.facturacionService.infoComprobante(this.data.id).subscribe({
      next: (response) => {
        this.comprobante.set(response);
        console.log("Llego la información: ", response);
      },
      error: (error) => {
        console.log("Error Recibido: ", error.error?.message);
      }
    });  
  }

  cerrar(){
    this.dialogRef.close({
      actualizado: true,
      id: this.comprobante()?.id,
      estado: this.comprobante()?.estado
    });
  }

  private dialog = inject(MatDialog);

  anularComprobante(id: number) {
    const dialogRef = this.dialog.open(ConfirmDialog, {
        width: '400px'
    });

    dialogRef.afterClosed().subscribe(confirmado => {
      
      if(confirmado) {
        console.log('Eliminado');
        this.facturacionService.anularComprobante(id, this.anular).subscribe({
          next: (response) => {
            console.log("Respuesta: ", response);
            this.cerrar();  
          },
          error: (error) => {
            console.log("Mensaje de Error: ", error.error?.message);
          }
        })       
      }else      
      console.log('Cancelado');
    });
  }

  pagarCuota(cuota: CuotaResponse ){
    const dialogRef = this.dialog.open(ModalPagarCuota, {
      data: {
        cuota: cuota,
        comprobante_id: this.comprobante()?.id
      },
      width: "600px"
    })

    dialogRef.afterClosed().subscribe(actualizar => {
      if(actualizar){
        this.cargarComprobante();
      }
    });

    console.log("Enviando: ", cuota);
  }
}
