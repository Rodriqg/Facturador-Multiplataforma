import { Component } from '@angular/core';
import { ListarProductos } from '../../components/listar-productos/listar-productos';

@Component({
  selector: 'app-producto-page',
  imports: [ListarProductos],
  templateUrl: './producto-page.html',
  styleUrl: './producto-page.scss',
})
export class ProductoPage {
  
}
