import { APP_INITIALIZER, NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HttpClientModule } from '@angular/common/http';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { KeycloakAngularModule, KeycloakService } from 'keycloak-angular';

import { AppRoutingModule } from './app-routing-module';
import { App } from './app';
import { Dashboard } from './ui/dashboard/dashboard';
import { Customers } from './ui/customers/customers';
import { Products } from './ui/products/products';
import { Categories } from './ui/categories/categories';
import { Orders } from './ui/orders/orders';
import { OrderDetails } from './ui/order-details/order-details';
import { Analytics } from './ui/analytics/analytics';
import { UserProfile } from './ui/profile/profile';

function initializeKeycloak(keycloak: KeycloakService) {
  return () =>
    keycloak.init({
      config: {
        url: 'http://localhost:8180',
        realm: 'orderflow',
        clientId: 'orderflow-frontend',
      },
      initOptions: {
        onLoad: 'check-sso',
        checkLoginIframe: false,
      },
    });
}

@NgModule({
  declarations: [App],
  imports: [
    BrowserModule,
    HttpClientModule,
    FormsModule,
    ReactiveFormsModule,
    KeycloakAngularModule,
    AppRoutingModule,
    Dashboard,
    Customers,
    Products,
    Categories,
    Orders,
    OrderDetails,
    Analytics,
    UserProfile
  ],
  providers: [
    {
      provide: APP_INITIALIZER,
      useFactory: initializeKeycloak,
      multi: true,
      deps: [KeycloakService],
    },
  ],
  bootstrap: [App],
})
export class AppModule { }
