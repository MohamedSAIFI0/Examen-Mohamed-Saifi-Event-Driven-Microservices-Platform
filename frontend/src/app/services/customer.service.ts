import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { Customer, CreateCustomerRequest, DomainEventRecord } from '../models/customer.model';

@Injectable({
  providedIn: 'root'
})
export class CustomerService {
  constructor(private api: ApiService) {}

  getAllCustomers(): Observable<Customer[]> {
    return this.api.get<Customer[]>('/api/customers/queries');
  }

  getCustomerById(id: string): Observable<Customer> {
    return this.api.get<Customer>(`/api/customers/queries/${id}`);
  }

  createCustomer(request: CreateCustomerRequest): Observable<string> {
    return this.api.post<string>('/api/customers/commands/create', request);
  }

  updateCustomer(id: string, request: CreateCustomerRequest): Observable<string> {
    return this.api.put<string>(`/api/customers/commands/update/${id}`, request);
  }

  deactivateCustomer(id: string): Observable<string> {
    return this.api.put<string>(`/api/customers/commands/deactivate/${id}`);
  }

  getCustomerEvents(id: string): Observable<DomainEventRecord[]> {
    return this.api.get<DomainEventRecord[]>(`/api/customers/commands/events/${id}`);
  }
}
