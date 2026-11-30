import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { Product, Category, CreateProductRequest, CreateCategoryRequest, UpdateStockRequest } from '../models/inventory.model';
import { DomainEventRecord } from '../models/customer.model';

@Injectable({
  providedIn: 'root'
})
export class InventoryService {
  constructor(private api: ApiService) {}

  getAllProducts(): Observable<Product[]> {
    return this.api.get<Product[]>('/api/inventory/queries/products');
  }

  getProductsByCategory(categoryId: string): Observable<Product[]> {
    return this.api.get<Product[]>(`/api/inventory/queries/products/by-category/${categoryId}`);
  }

  getAllCategories(): Observable<Category[]> {
    return this.api.get<Category[]>('/api/inventory/queries/categories');
  }

  createCategory(request: CreateCategoryRequest): Observable<string> {
    return this.api.post<string>('/api/inventory/commands/categories/create', request);
  }

  createProduct(request: CreateProductRequest): Observable<string> {
    return this.api.post<string>('/api/inventory/commands/products/create', request);
  }

  updateStock(request: UpdateStockRequest): Observable<string> {
    return this.api.put<string>('/api/inventory/commands/products/update-stock', request);
  }

  getProductEvents(id: string): Observable<DomainEventRecord[]> {
    return this.api.get<DomainEventRecord[]>(`/api/inventory/commands/events/${id}`);
  }
}
