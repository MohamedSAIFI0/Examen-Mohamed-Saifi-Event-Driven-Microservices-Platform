import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { KeycloakService } from 'keycloak-angular';
import { OrderService } from '../../services/order.service';
import { CustomerService } from '../../services/customer.service';
import { InventoryService } from '../../services/inventory.service';
import { Order, CreateOrderRequest, CreateOrderLineRequest } from '../../models/order.model';
import { Customer } from '../../models/customer.model';
import { Product } from '../../models/inventory.model';

@Component({
  selector: 'app-orders',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './orders.html',
  styleUrls: ['./orders.css']
})
export class Orders implements OnInit {
  orders: Order[] = [];
  customers: Customer[] = [];
  products: Product[] = [];

  loading: boolean = false;
  isAdmin: boolean = false;

  // New Order Wizard Modal
  showCreateModal: boolean = false;
  selectedCustomerId: string = '';
  deliveryAddress: string = '';
  newOrderLines: CreateOrderLineRequest[] = [];

  constructor(
    private orderService: OrderService,
    private customerService: CustomerService,
    private inventoryService: InventoryService,
    private keycloak: KeycloakService
  ) { }

  ngOnInit(): void {
    this.isAdmin = this.keycloak.getUserRoles().includes('ADMIN');
    this.loadOrders();
    this.loadPrerequisites();
  }

  loadOrders(): void {
    this.loading = true;
    this.orderService.getAllOrders().subscribe({
      next: (data) => {
        this.orders = data;
        this.loading = false;
      },
      error: (e) => {
        console.error('Error fetching orders', e);
        this.loading = false;
      }
    });
  }

  loadPrerequisites(): void {
    this.customerService.getAllCustomers().subscribe({
      next: (custs) => (this.customers = custs),
      error: (e) => console.warn('Could not fetch customers for order wizard', e)
    });

    this.inventoryService.getAllProducts().subscribe({
      next: (prods) => (this.products = prods.filter(p => p.status === 'AVAILABLE')),
      error: (e) => console.warn('Could not fetch available products', e)
    });
  }

  openCreateModal(): void {
    this.selectedCustomerId = this.customers.length > 0 ? this.customers[0].id : '';
    this.deliveryAddress = '';
    this.newOrderLines = [
      {
        productId: this.products.length > 0 ? this.products[0].id : '',
        quantity: 1,
        unitPrice: this.products.length > 0 ? this.products[0].price : 0,
        discount: 0
      }
    ];
    this.showCreateModal = true;
  }

  closeCreateModal(): void {
    this.showCreateModal = false;
  }

  addOrderLine(): void {
    const firstProduct = this.products.length > 0 ? this.products[0] : null;
    this.newOrderLines.push({
      productId: firstProduct ? firstProduct.id : '',
      quantity: 1,
      unitPrice: firstProduct ? firstProduct.price : 0,
      discount: 0
    });
  }

  removeOrderLine(index: number): void {
    if (this.newOrderLines.length > 1) {
      this.newOrderLines.splice(index, 1);
    }
  }

  onProductSelected(index: number): void {
    const line = this.newOrderLines[index];
    const product = this.products.find(p => p.id === line.productId);
    if (product) {
      line.unitPrice = product.price;
    }
  }

  calculateOrderTotal(): number {
    return this.newOrderLines.reduce((sum, line) => {
      const lineTotal = (line.quantity * line.unitPrice) - line.discount;
      return sum + (lineTotal > 0 ? lineTotal : 0);
    }, 0);
  }

  submitCreateOrder(): void {
    if (!this.selectedCustomerId || !this.deliveryAddress || this.newOrderLines.length === 0) return;

    const request: CreateOrderRequest = {
      customerId: this.selectedCustomerId,
      deliveryAddress: this.deliveryAddress,
      orderLines: this.newOrderLines
    };

    this.orderService.createOrder(request).subscribe({
      next: () => {
        this.closeCreateModal();
        this.loadOrders();
      },
      error: (e) => console.error('Error creating order', e)
    });
  }

  prepareOrder(order: Order): void {
    this.orderService.prepareOrder(order.id).subscribe({
      next: () => this.loadOrders(),
      error: (e) => console.error('Error preparing order', e)
    });
  }

  shipOrder(order: Order): void {
    this.orderService.shipOrder(order.id).subscribe({
      next: () => this.loadOrders(),
      error: (e) => console.error('Error shipping order', e)
    });
  }

  deliverOrder(order: Order): void {
    this.orderService.deliverOrder(order.id).subscribe({
      next: () => this.loadOrders(),
      error: (e) => console.error('Error delivering order', e)
    });
  }

  cancelOrder(order: Order): void {
    const reason = prompt('Enter cancellation reason:', 'Customer requested cancellation');
    if (reason) {
      this.orderService.cancelOrder(order.id, reason).subscribe({
        next: () => this.loadOrders(),
        error: (e) => console.error('Error cancelling order', e)
      });
    }
  }
}
