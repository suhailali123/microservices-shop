import { Routes } from '@angular/router';
import { ProductsComponent } from './pages/products.component';
import { InventoryComponent } from './pages/inventory.component';
import { OrdersComponent } from './pages/orders.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'products' },
  { path: 'products', component: ProductsComponent },
  { path: 'inventory', component: InventoryComponent },
  { path: 'orders', component: OrdersComponent },
  { path: '**', redirectTo: 'products' }
];
