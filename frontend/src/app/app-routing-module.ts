import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { authGuard } from './guards/auth-guard';
import { Dashboard } from './ui/dashboard/dashboard';
import { Customers } from './ui/customers/customers';
import { Products } from './ui/products/products';
import { Categories } from './ui/categories/categories';
import { Orders } from './ui/orders/orders';
import { OrderDetails } from './ui/order-details/order-details';
import { Analytics } from './ui/analytics/analytics';
import { UserProfile } from './ui/profile/profile';

const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'dashboard', component: Dashboard, canActivate: [authGuard] },
  { path: 'customers', component: Customers, canActivate: [authGuard], data: { roles: ['ADMIN', 'USER'] } },
  { path: 'products', component: Products, canActivate: [authGuard], data: { roles: ['ADMIN', 'USER'] } },
  { path: 'categories', component: Categories, canActivate: [authGuard], data: { roles: ['ADMIN', 'USER'] } },
  { path: 'orders', component: Orders, canActivate: [authGuard], data: { roles: ['ADMIN', 'USER'] } },
  { path: 'order-details/:id', component: OrderDetails, canActivate: [authGuard], data: { roles: ['ADMIN', 'USER'] } },
  { path: 'analytics', component: Analytics, canActivate: [authGuard], data: { roles: ['ADMIN', 'USER'] } },
  { path: 'profile', component: UserProfile, canActivate: [authGuard] },
  { path: '**', redirectTo: 'dashboard' }
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule],
})
export class AppRoutingModule { }
