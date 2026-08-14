import { Component } from '@angular/core';
import { ListarClientes } from '../../components/listar-clientes/listar-clientes';

@Component({
  selector: 'app-cliente-page',
  imports: [ListarClientes],
  templateUrl: './cliente-page.html',
  styleUrl: './cliente-page.scss',
})
export class ClientePage {}
