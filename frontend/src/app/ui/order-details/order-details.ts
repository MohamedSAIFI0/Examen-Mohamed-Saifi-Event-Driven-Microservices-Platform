import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { OrderService } from '../../services/order.service';
import { CustomerService } from '../../services/customer.service';
import { Order } from '../../models/order.model';
import { Customer, DomainEventRecord } from '../../models/customer.model';

@Component({
  selector: 'app-order-details',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './order-details.html',
  styleUrls: ['./order-details.css']
})
export class OrderDetails implements OnInit {
  orderId: string = '';
  order?: Order;
  customer?: Customer;
  orderEvents: DomainEventRecord[] = [];
  loading: boolean = true;

  constructor(
    private route: ActivatedRoute,
    private orderService: OrderService,
    private customerService: CustomerService
  ) { }

  ngOnInit(): void {
    this.orderId = this.route.snapshot.paramMap.get('id') || '';
    if (this.orderId) {
      this.loadOrderDetails();
    }
  }

  loadOrderDetails(): void {
    this.loading = true;
    this.orderService.getOrderById(this.orderId).subscribe({
      next: (data) => {
        this.order = data;
        this.loading = false;
        if (data.customerId) {
          this.customerService.getCustomerById(data.customerId).subscribe({
            next: (c) => (this.customer = c),
            error: (e) => console.warn('Could not fetch customer details', e)
          });
        }
      },
      error: (e) => {
        console.error('Error fetching order', e);
        this.loading = false;
      }
    });

    this.orderService.getOrderEvents(this.orderId).subscribe({
      next: (events) => (this.orderEvents = events),
      error: (e) => console.warn('Could not fetch order events from Axon Event Store', e)
    });
  }
}
