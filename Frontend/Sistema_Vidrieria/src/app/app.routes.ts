import { Routes } from '@angular/router';
import { Shell } from './core/layout/shell/shell';

export const routes: Routes = [
    {
        path: '', 
        component: Shell,
        children: [
            { path: 'facturacion', loadChildren: () => import('./features/facturacion/facturacion.routes').then(m => m.FACTURACION_ROUTES) }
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
