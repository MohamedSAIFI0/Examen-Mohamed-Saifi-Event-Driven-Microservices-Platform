import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { KeycloakService } from 'keycloak-angular';
import { InventoryService } from '../../services/inventory.service';
import { Product, Category, CreateProductRequest, UpdateStockRequest } from '../../models/inventory.model';
import { DomainEventRecord } from '../../models/customer.model';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './products.html',
  styleUrls: ['./products.css']
})
export class Products implements OnInit {
  products: Product[] = [];
  categories: Category[] = [];
  filteredProducts: Product[] = [];

  searchQuery: string = '';
  selectedCategoryId: string = '';
  loading: boolean = false;
  isAdmin: boolean = false;

  // Create Product Modal
  showCreateModal: boolean = false;
  newProduct: CreateProductRequest = {
    name: '',
    price: 0,
    quantity: 0,
    categoryId: ''
  };

  // Stock Update Modal
  showStockModal: boolean = false;
  stockProduct?: Product;
  quantityDelta: number = 0;

  // Axon Events Modal
  showEventsModal: boolean = false;
  selectedProductName: string = '';
  productEvents: DomainEventRecord[] = [];

  constructor(
    private inventoryService: InventoryService,
    private keycloak: KeycloakService
  ) { }

  ngOnInit(): void {
    this.isAdmin = this.keycloak.getUserRoles().includes('ADMIN');
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.inventoryService.getAllCategories().subscribe({
      next: (cats) => (this.categories = cats),
      error: (e) => console.error('Error fetching categories', e)
    });

    this.inventoryService.getAllProducts().subscribe({
      next: (data) => {
        this.products = data;
        this.filterProducts();
        this.loading = false;
      },
      error: (e) => {
        console.error('Error fetching products', e);
        this.loading = false;
      }
    });
  }

  filterProducts(): void {
    let result = [...this.products];
    if (this.selectedCategoryId) {
      result = result.filter(p => p.category?.id === this.selectedCategoryId);
    }
    if (this.searchQuery) {
      const q = this.searchQuery.toLowerCase();
      result = result.filter(p => p.name.toLowerCase().includes(q));
    }
    this.filteredProducts = result;
  }

  openCreateModal(): void {
    this.newProduct = {
      name: '',
      price: 0,
      quantity: 0,
      categoryId: this.categories.length > 0 ? this.categories[0].id : ''
    };
    this.showCreateModal = true;
  }

  closeCreateModal(): void {
    this.showCreateModal = false;
  }

  submitCreateProduct(): void {
    if (!this.newProduct.name || this.newProduct.price <= 0 || !this.newProduct.categoryId) return;

    this.inventoryService.createProduct(this.newProduct).subscribe({
      next: () => {
        this.closeCreateModal();
        this.loadData();
      },
      error: (e) => console.error('Error creating product', e)
    });
  }

  openStockModal(product: Product): void {
    this.stockProduct = product;
    this.quantityDelta = 0;
    this.showStockModal = true;
  }

  closeStockModal(): void {
    this.showStockModal = false;
  }

  submitStockUpdate(): void {
    if (!this.stockProduct || this.quantityDelta === 0) return;

    const req: UpdateStockRequest = {
      productId: this.stockProduct.id,
      quantityDelta: this.quantityDelta
    };

    this.inventoryService.updateStock(req).subscribe({
      next: () => {
        this.closeStockModal();
        this.loadData();
      },
      error: (e) => console.error('Error updating stock', e)
    });
  }

  viewEvents(product: Product): void {
    this.selectedProductName = product.name;
    this.inventoryService.getProductEvents(product.id).subscribe({
      next: (events) => {
        this.productEvents = events;
        this.showEventsModal = true;
      },
      error: (e) => console.error('Error fetching product events', e)
    });
  }

  closeEventsModal(): void {
    this.showEventsModal = false;
  }
}
