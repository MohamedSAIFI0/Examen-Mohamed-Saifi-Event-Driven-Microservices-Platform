import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { Order, CreateOrderRequest } from '../models/order.model';
import { DomainEventRecord } from '../models/customer.model';

@Injectable({
  providedIn: 'root'
})
export class OrderService {
  constructor(private api: ApiService) {}

  getAllOrders(): Observable<Order[]> {
    return this.api.get<Order[]>('/api/orders/queries');
  }

  getOrderById(id: string): Observable<Order> {
    return this.api.get<Order>(`/api/orders/queries/${id}`);
  }

  getOrdersByCustomer(customerId: string): Observable<Order[]> {
    return this.api.get<Order[]>(`/api/orders/queries/customer/${customerId}`);
  }

  createOrder(request: CreateOrderRequest): Observable<string> {
    return this.api.post<string>('/api/orders/commands/create', request);
  }

  cancelOrder(id: string, reason: string): Observable<string> {
    return this.api.put<string>(`/api/orders/commands/cancel/${id}?reason=${encodeURIComponent(reason)}`);
  }

  prepareOrder(id: string): Observable<string> {
    return this.api.put<string>(`/api/orders/commands/prepare/${id}`);
  }

  shipOrder(id: string): Observable<string> {
    return this.api.put<string>(`/api/orders/commands/ship/${id}`);
  }

  deliverOrder(id: string): Observable<string> {
    return this.api.put<string>(`/api/orders/commands/deliver/${id}`);
  }

  getOrderEvents(id: string): Observable<DomainEventRecord[]> {
    return this.api.get<DomainEventRecord[]>(`/api/orders/commands/events/${id}`);
  }
}
