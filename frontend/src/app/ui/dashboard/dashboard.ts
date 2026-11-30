import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Subscription } from 'rxjs';
import { CustomerService } from '../../services/customer.service';
import { InventoryService } from '../../services/inventory.service';
import { OrderService } from '../../services/order.service';
import { AnalyticsService } from '../../services/analytics.service';
import { Order } from '../../models/order.model';
import { Product } from '../../models/inventory.model';
import { OrderAnalyticsWindow } from '../../models/analytics.model';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './dashboard.html',
  styleUrls: ['./dashboard.css']
})
export class Dashboard implements OnInit, OnDestroy {
  totalCustomers: number = 0;
  totalProducts: number = 0;
  totalOrders: number = 0;
  totalRevenue: number = 0;

  recentOrders: Order[] = [];
  stockAlerts: Product[] = [];
  latestAnalytics: OrderAnalyticsWindow | null = null;

  loading: boolean = true;
  private sseSub?: Subscription;

  constructor(
    private customerService: CustomerService,
    private inventoryService: InventoryService,
    private orderService: OrderService,
    private analyticsService: AnalyticsService
  ) {}

  ngOnInit(): void {
    this.loadData();
    this.subscribeLiveAnalytics();
  }

  ngOnDestroy(): void {
    if (this.sseSub) {
      this.sseSub.unsubscribe();
    }
  }

  loadData(): void {
    this.loading = true;

    this.customerService.getAllCustomers().subscribe({
      next: (data) => (this.totalCustomers = data.length),
      error: (e) => console.warn('Could not fetch customers', e)
    });

    this.inventoryService.getAllProducts().subscribe({
      next: (products) => {
        this.totalProducts = products.length;
        this.stockAlerts = products.filter(p => p.quantity <= 5 || p.status === 'OUT_OF_STOCK');
      },
      error: (e) => console.warn('Could not fetch products', e)
    });

    this.orderService.getAllOrders().subscribe({
      next: (orders) => {
        this.totalOrders = orders.length;
        this.totalRevenue = orders
          .filter(o => o.status !== 'CANCELLED')
          .reduce((sum, o) => sum + (o.totalAmount || 0), 0);
        this.recentOrders = orders.slice(0, 5);
        this.loading = false;
      },
      error: (e) => {
        console.warn('Could not fetch orders', e);
        this.loading = false;
      }
    });

    this.analyticsService.getLatestAnalytics().subscribe({
      next: (data) => (this.latestAnalytics = data),
      error: (e) => console.warn('Could not fetch latest analytics', e)
    });
  }

  subscribeLiveAnalytics(): void {
    this.sseSub = this.analyticsService.connectLiveStream().subscribe({
      next: (windowData) => {
        this.latestAnalytics = windowData;
      },
      error: (e) => console.warn('SSE stream error', e)
    });
  }
}
