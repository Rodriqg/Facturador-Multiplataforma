import { Component, inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { DecimalPipe } from '@angular/common';
import { PreviewComprobanteResponse } from '../../models/response/preview-comprobante-response';

@Component({
  selector: 'app-confirmar-comprobante',
  imports: [MatDialogModule, MatButtonModule, DecimalPipe],
  templateUrl: './confirmar-comprobante.html',
  styleUrl: './confirmar-comprobante.scss',
})
export class ConfirmarComprobante {

  public data = inject<PreviewComprobanteResponse>(MAT_DIALOG_DATA);
  private dialogRef = inject(MatDialogRef<ConfirmarComprobante>);

  cerrar() {
    this.dialogRef.close(false); // Retorna false si cancela
  }

  confirmar() {
    this.dialogRef.close(true); // Retorna true si confirma
  }
}
