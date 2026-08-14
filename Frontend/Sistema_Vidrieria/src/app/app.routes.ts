import { Routes } from '@angular/router';
import { Shell } from './core/layout/shell/shell';

export const routes: Routes = [
    {
        path: '', 
        component: Shell,
        children: [
            { path: 'facturacion', loadChildren: () => import('./features/facturacion/facturacion.routes').then(m => m.FACTURACION_ROUTES) },
            { path: 'clientes', loadChildren: () => import('./features/cliente/cliente.routes').then(m => m.CLIENTE_ROUTES) },
            { path: 'productos', loadChildren: () => import('./features/producto/producto.routes').then(m => m.PRODUCTO_ROUTES) }
        
        ]
    }
    // {
    //     path: '', 
    //     component: FacturacionPage,
    //     children: [
    //         { path: 'facturacion', loadChildren: () => import('./features/facturacion/facturacion.routes').then(m => m.FACTURACION_ROUTES) }
    //     ]
    // }
];
