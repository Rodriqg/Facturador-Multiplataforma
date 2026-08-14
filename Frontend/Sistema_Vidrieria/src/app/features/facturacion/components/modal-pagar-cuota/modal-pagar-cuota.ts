import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormField, MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { CuotaResponse } from '../../models/response/cuota-response';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { MatOptionModule } from '@angular/material/core';
import { FacturacionService } from '../../facturacion-service';
import { CuotaPatchRequest } from '../../models/request/cuota-patch-request';
import { MetodoPago } from '../../models/metodo-pago.model';
import { MatInputModule } from '@angular/material/input';



@Component({
  selector: 'app-modal-pagar-cuota',
  imports: [
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    FormsModule
  ],
  templateUrl: './modal-pagar-cuota.html',
  styleUrl: './modal-pagar-cuota.scss',
})
export class ModalPagarCuota {

  private facturacionService = inject(FacturacionService);

  private dialogRef = inject(MatDialogRef<ModalPagarCuota>);
  data = inject<{
    cuota : CuotaResponse,
    comprobante_id: number;
  }>(MAT_DIALOG_DATA);
  metodoPago: MetodoPago | null = null;

  confirmar() { 
    if(this.metodoPago){
      const request: CuotaPatchRequest = { metodo_pago: this.metodoPago };

      this.facturacionService.registrarPagoCuota(this.data.comprobante_id, this.data.cuota.id, request).subscribe({
        next: (response) => {
          console.log("Respuesta: ", response);
          this.dialogRef.close(this.metodoPago); 
        },
        error: (error) => {
          console.log("Error: ", error);
        }
      })
    }
    

  }
  cerrar() { this.dialogRef.close(); }
}
