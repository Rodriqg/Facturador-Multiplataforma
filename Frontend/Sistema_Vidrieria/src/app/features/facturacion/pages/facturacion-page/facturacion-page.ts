import { Component } from '@angular/core';
import { ListarComprobantes } from "../../components/listar-comprobantes/listar-comprobantes";

@Component({
  selector: 'app-facturacion-page',
  imports: [ListarComprobantes],
  templateUrl: './facturacion-page.html',
  styleUrl: './facturacion-page.scss',
})
export class FacturacionPage {}
