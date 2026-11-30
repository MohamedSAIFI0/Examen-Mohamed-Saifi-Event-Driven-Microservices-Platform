import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { KeycloakService } from 'keycloak-angular';
import { CustomerService } from '../../services/customer.service';
import { Customer, CreateCustomerRequest, DomainEventRecord } from '../../models/customer.model';

@Component({
  selector: 'app-customers',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './customers.html',
  styleUrls: ['./customers.css']
})
export class Customers implements OnInit {
  customers: Customer[] = [];
  filteredCustomers: Customer[] = [];
  searchQuery: string = '';
  loading: boolean = false;
  isAdmin: boolean = false;

  // New Customer Form State
  showModal: boolean = false;
  newCustomer: CreateCustomerRequest = {
    name: '',
    address: '',
    email: '',
    phone: ''
  };

  // Event History Modal
  showEventsModal: boolean = false;
  selectedCustomerName: string = '';
  customerEvents: DomainEventRecord[] = [];

  constructor(
    private customerService: CustomerService,
    private keycloak: KeycloakService
  ) { }

  ngOnInit(): void {
    this.isAdmin = this.keycloak.getUserRoles().includes('ADMIN');
    this.loadCustomers();
  }

  loadCustomers(): void {
    this.loading = true;
    this.customerService.getAllCustomers().subscribe({
      next: (data) => {
        this.customers = data;
        this.filterCustomers();
        this.loading = false;
      },
      error: (e) => {
        console.error('Error loading customers', e);
        this.loading = false;
      }
    });
  }

  filterCustomers(): void {
    if (!this.searchQuery) {
      this.filteredCustomers = [...this.customers];
      return;
    }
    const q = this.searchQuery.toLowerCase();
    this.filteredCustomers = this.customers.filter(c =>
      c.name.toLowerCase().includes(q) ||
      c.email.toLowerCase().includes(q) ||
      c.address.toLowerCase().includes(q)
    );
  }

  openCreateModal(): void {
    this.newCustomer = { name: '', address: '', email: '', phone: '' };
    this.showModal = true;
  }

  closeCreateModal(): void {
    this.showModal = false;
  }

  submitCreateCustomer(): void {
    if (!this.newCustomer.name || !this.newCustomer.email) return;

    this.customerService.createCustomer(this.newCustomer).subscribe({
      next: (id) => {
        this.closeCreateModal();
        this.loadCustomers();
      },
      error: (e) => console.error('Error creating customer', e)
    });
  }

  viewEvents(customer: Customer): void {
    this.selectedCustomerName = customer.name;
    this.customerService.getCustomerEvents(customer.id).subscribe({
      next: (events) => {
        this.customerEvents = events;
        this.showEventsModal = true;
      },
      error: (e) => console.error('Error loading customer events', e)
    });
  }

  closeEventsModal(): void {
    this.showEventsModal = false;
  }
}
