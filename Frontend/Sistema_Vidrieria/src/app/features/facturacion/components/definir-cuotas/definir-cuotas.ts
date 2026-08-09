import { Component, inject, signal, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatIconModule } from '@angular/material/icon';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { provideNativeDateAdapter } from '@angular/material/core';
import { DecimalPipe } from '@angular/common';
import { formatDateTime } from '../../../../shared/functions/format-date-time';

export interface CuotaItem {
  monto: number;
  fecha: Date | null;
}

@Component({
  selector: 'app-definir-cuotas',
  imports: [
    MatDialogModule, MatButtonModule, MatFormFieldModule, 
    MatInputModule, MatIconModule, MatDatepickerModule, 
    FormsModule, DecimalPipe
  ],
  providers: [provideNativeDateAdapter()], // Necesario para el matDatepicker
  templateUrl: './definir-cuotas.html',
  styleUrl: './definir-cuotas.scss'
})
export class DefinirCuotas {
  
  private dialogRef = inject(MatDialogRef<DefinirCuotas>);
  
  // Recibimos el total desde el componente padre
  data = inject(MAT_DIALOG_DATA) as {
    total: number;
    cuotas: number;
  }

  numeroCuotas = signal<number>(this.data.cuotas);
  cuotas = signal<CuotaItem[]>([]);

  // Computados para los totales y validaciones
  sumaActual = computed(() => {
    return this.cuotas().reduce((sum, cuota) => sum + (cuota.monto || 0), 0);
  });

  diferencia = computed(() => {
    return Math.abs(this.data.total - this.sumaActual());
  });

  // Permitimos un margen de error de 0.01 céntimos por redondeos
  cuadraTotal = computed(() => this.diferencia() < 0.01); 

  generarAutomatico(diasIntervalo: number) {
    const num = this.numeroCuotas() || 1;
    if (num < 1) return;

    // Calcular monto base y redondear a 2 decimales
    const montoBase = Math.floor((this.data.total / num) * 100) / 100;
    const nuevasCuotas: CuotaItem[] = [];
    let sumaAcumulada = 0;

    for (let i = 0; i < num; i++) {
      let fecha = new Date();
      // Agregar los días correspondientes (ej: si es 30 días -> 30, 60, 90...)
      fecha.setDate(fecha.getDate() + (diasIntervalo * (i + 1)));
      
      let monto = montoBase;
      
      // En la última cuota ajustamos cualquier céntimo faltante
      if (i === num - 1) {
        monto = Number((this.data.total - sumaAcumulada).toFixed(2));
      }
      
      sumaAcumulada += monto;
      nuevasCuotas.push({ monto, fecha });
    }

    this.cuotas.set(nuevasCuotas);
  }

  agregarCuotaVacia() {
    this.cuotas.update(lista => [...lista, { monto: 0, fecha: null }]);
  }

  actualizarMonto(index: number, valor: number) {
    this.cuotas.update(lista => {
      const nuevaLista = [...lista];
      nuevaLista[index].monto = valor;
      return nuevaLista;
    });
  }

  actualizarFecha(index: number, fecha: Date) {
    this.cuotas.update(lista => {
      const nuevaLista = [...lista];
      nuevaLista[index].fecha = fecha;
      return nuevaLista;
    });
  }

  eliminarCuota(index: number) {
    this.cuotas.update(lista => lista.filter((_, i) => i !== index));
  }

  cerrar() {
    this.dialogRef.close();
  }

  confirmar() {
    if (this.cuadraTotal()) {
      // Formatear las fechas para el backend (ISO string)
      const cuotasFormateadas = this.cuotas().map(c => ({
        monto: c.monto,
        fecha_vencimiento: c.fecha ? formatDateTime(c.fecha) : null
      }));
      this.dialogRef.close(cuotasFormateadas);
    }
  }
}