import { Component, inject, signal, computed, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatIconModule } from '@angular/material/icon';
import { DecimalPipe } from '@angular/common';

import { FacturacionService } from '../../facturacion-service';
import { ComprobanteRequest } from '../../models/request/comprobante-request';
import { DetalleComprobanteItemRequest } from '../../models/request/detalle-comprobante-item-request';
import { ProductoListItemResponse } from '../../../producto/models/response/producto-list-item-response';
import { SelectorProducto } from '../selector-producto/selector-producto';
import { DefinirCuotas } from '../definir-cuotas/definir-cuotas';
import { CuotaRequest } from '../../models/request/cuota-request';
import { PreviewVentaRequest } from '../../models/request/preview-venta-request';
import { ConfirmarComprobante } from '../confirmar-comprobante/confirmar-comprobante';
import { combineLatest, startWith } from 'rxjs';


interface ItemAgregado extends DetalleComprobanteItemRequest {
  nombreProducto: string;
}

@Component({
  selector: 'app-crear-detalle-comprobante',
  imports: [
    MatDialogModule, MatButtonModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatIconModule,
    ReactiveFormsModule, DecimalPipe
  ],
  templateUrl: './crear-detalle-comprobante.html',
  styleUrl: './crear-detalle-comprobante.scss',
})
export class CrearDetalleComprobante implements OnInit{

  private fb = inject(FormBuilder);
  private dialog = inject(MatDialog);
  private dialogRef = inject(MatDialogRef<CrearDetalleComprobante>);
  private facturacionService = inject(FacturacionService);

  // Datos que vienen del formulario padre (crear-comprobante)
  private datosComprobante = inject<any>(MAT_DIALOG_DATA);
  tipo_pago: string = this.datosComprobante.tipo_pago;
  cuotas_seleccionadas: number = this.datosComprobante.cuotas;

  productoSeleccionado = signal<ProductoListItemResponse | null>(null);
  items = signal<ItemAgregado[]>([]);

  itemForm: FormGroup = this.fb.group({
    cantidad: [1, [Validators.required, Validators.min(1)]],
    modo_precio: ['UNITARIO', Validators.required],
    precio_con_igv: [null, [Validators.required, Validators.min(0)]],
    ancho_cm: [null],
    alto_cm: [null],
    cantidad_medida: [null],
    info_extra: [null],
  });

  totalEstimado = computed(() =>
    this.items().reduce((suma, item) => {
      const cantidad = item.cantidad;
      const monto = item.modo_precio === 'TOTAL'
        ? item.precio_con_igv
        : item.precio_con_igv * cantidad;
      return suma + monto;
    }, 0)
  );

  buscarProducto() {
    const dialogRef = this.dialog.open(SelectorProducto, {
      width: '900px'
    });

    dialogRef.afterClosed().subscribe((producto: ProductoListItemResponse) => {
      if (producto) {
        this.productoSeleccionado.set(producto);
        this.actualizarValidaciones(producto.unidad_medida);
      }
    });
  }
  precioSugerido = signal<number | null>(null);
  ngOnInit(){
    const ancho$ = this.itemForm.get('ancho_cm')!.valueChanges.pipe(
      startWith(this.itemForm.get('ancho_cm')!.value)
    );
    const alto$ = this.itemForm.get('alto_cm')!.valueChanges.pipe(
      startWith(this.itemForm.get('alto_cm')!.value)
    );
    const cantidadMedida$ = this.itemForm.get('cantidad_medida')!.valueChanges.pipe(
      startWith(this.itemForm.get('cantidad_medida')!.value)
    );
    const modoPrecio$ = this.itemForm.get('modo_precio')!.valueChanges.pipe(
      startWith(this.itemForm.get('modo_precio')!.value)
    );
    const cantidad$ = this.itemForm.get('cantidad')!.valueChanges.pipe(
      startWith(this.itemForm.get('cantidad')!.value)
    );

    combineLatest([ancho$, alto$, cantidadMedida$, modoPrecio$, cantidad$]).subscribe(
      ([ancho, alto, cantidadMedida, modoPrecio, cantidad]) => {

        const producto = this.productoSeleccionado();
        if (!producto) { this.precioSugerido.set(null); return; }

        let medida: number | null = null;
        if (producto.unidad_medida === 'PIE2' && ancho && alto) {
          medida = (ancho * alto) / 900;
        } else if (producto.unidad_medida === 'METRO' && cantidadMedida) {
          medida = cantidadMedida;
        }

        if (medida === null) { this.precioSugerido.set(null); return; }

                const precio = modoPrecio === 'UNITARIO'
          ? medida * producto.precio_unidad_con_igv
          : medida * producto.precio_unidad_con_igv * cantidad;

        this.precioSugerido.set(precio);
        this.itemForm.patchValue({ precio_con_igv: precio }, { emitEvent: false });
    });
  }


  // Método para aplicar validaciones obligatorias según la unidad de medida
  private actualizarValidaciones(unidadMedida: string) {
    // 1. Limpiar valores y validaciones previas
    this.itemForm.patchValue({
      ancho_cm: null,
      alto_cm: null,
      cantidad_medida: null,
      info_extra: null
    });
    
    this.itemForm.get('ancho_cm')?.clearValidators();
    this.itemForm.get('alto_cm')?.clearValidators();
    this.itemForm.get('cantidad_medida')?.clearValidators();

    // 2. Aplicar nuevas validaciones
    if (unidadMedida === 'PIE2') {
      this.itemForm.get('ancho_cm')?.setValidators([Validators.required, Validators.min(0.1)]);
      this.itemForm.get('alto_cm')?.setValidators([Validators.required, Validators.min(0.1)]);
    } else if (unidadMedida === 'METRO') {
      this.itemForm.get('cantidad_medida')?.setValidators([Validators.required, Validators.min(0.1)]);
    }

    // 3. Refrescar estado del formulario
    this.itemForm.get('ancho_cm')?.updateValueAndValidity();
    this.itemForm.get('alto_cm')?.updateValueAndValidity();
    this.itemForm.get('cantidad_medida')?.updateValueAndValidity();
  }

  agregarItem() {
    const producto = this.productoSeleccionado();
    if (!producto || this.itemForm.invalid) return;

    const valores = this.itemForm.getRawValue();

    // Aseguramos que se envíe 'null' si el campo no aplica (según el contrato)
    const nuevoItem: ItemAgregado = {
      producto_id: producto.id,
      cantidad: valores.cantidad,
      modo_precio: valores.modo_precio,
      precio_con_igv: valores.precio_con_igv,
      cantidad_medida: valores.cantidad_medida ?? null,
      ancho_cm: valores.ancho_cm ?? null,
      alto_cm: valores.alto_cm ?? null,
      info_extra: valores.info_extra || null,
      nombreProducto: producto.nombre,
    };

    this.items.update(lista => [...lista, nuevoItem]);

    // Reset para el siguiente ítem
    this.productoSeleccionado.set(null);
    this.itemForm.reset({ cantidad: 1, modo_precio: 'UNITARIO' });
    this.cuotasDefinidas.set(false);
  }

  eliminarItem(index: number) {
    this.items.update(lista => lista.filter((_, i) => i !== index));
    this.cuotasDefinidas.set(false);
  }

  cuotasDefinidas = signal<boolean>(false);
  cuotasFinales: any[] = [];
  cuotasCreadas: CuotaRequest[] = [];

  definirCuotas() {
    if (this.items().length === 0) return;

    const dialogRef = this.dialog.open(DefinirCuotas, {
      data:  {
        total: this.totalEstimado(),
        cuotas: this.cuotas_seleccionadas
      },
      width: '700px'
    })

    dialogRef.afterClosed().subscribe(resultadoCuotas => {
      if (resultadoCuotas) {
        this.cuotasFinales = resultadoCuotas;
        this.cuotasDefinidas.set(true); // Habilita el botón de "Crear Comprobante"
      }
    });
  }

  confirmarComprobante() {
    if (this.items().length === 0) return;

    const request: ComprobanteRequest = {
      tipo_documento: this.datosComprobante.tipo_documento,
      tipo_pago: this.datosComprobante.tipo_pago,
      es_detraccion: this.datosComprobante.es_detraccion,
      cliente_id: this.datosComprobante.cliente_id,
      items: this.items().map(({ nombreProducto, ...item }) => item),
      cuotas: this.cuotasFinales
    };

    const previewRequest: PreviewVentaRequest = {
      items: this.items().map(({ nombreProducto, ...item }) => item)
    }

    this.facturacionService.previewComprobante(previewRequest).subscribe({
      next: (response) => {        
        const dialogRef = this.dialog.open(ConfirmarComprobante, {
          width: '600px',
          disableClose: true,
          data: response
        });

        dialogRef.afterClosed().subscribe((confirmado: boolean) => {
          if (confirmado) {
            this.ejecutarCreacionComprobante(request);
          }
        });
      },
      error: (error) => {
        console.log("Error: ", error);
      }
    })
  }

  private ejecutarCreacionComprobante(request: ComprobanteRequest) {
    this.facturacionService.crearComprobante(request).subscribe({
      next: (response) => {
        console.log('Comprobante creado: ', response);
        // Cerramos el dialog padre devolviendo el éxito
        this.dialogRef.close({ creado: true, id: response.id });
      },
      error: (error) => {
        console.log('Error al crear: ', error.error?.message);
      }
    });
  }

  cerrar() {
    this.dialogRef.close();
  }
}