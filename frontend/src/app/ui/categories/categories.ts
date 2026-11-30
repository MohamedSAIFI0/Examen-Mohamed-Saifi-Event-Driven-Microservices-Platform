import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { KeycloakService } from 'keycloak-angular';
import { InventoryService } from '../../services/inventory.service';
import { Category, CreateCategoryRequest } from '../../models/inventory.model';

@Component({
  selector: 'app-categories',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './categories.html',
  styleUrls: ['./categories.css']
})
export class Categories implements OnInit {
  categories: Category[] = [];
  loading: boolean = false;
  isAdmin: boolean = false;

  showModal: boolean = false;
  newCategory: CreateCategoryRequest = {
    name: '',
    description: ''
  };

  constructor(
    private inventoryService: InventoryService,
    private keycloak: KeycloakService
  ) {}

  ngOnInit(): void {
    this.isAdmin = this.keycloak.getUserRoles().includes('ADMIN');
    this.loadCategories();
  }

  loadCategories(): void {
    this.loading = true;
    this.inventoryService.getAllCategories().subscribe({
      next: (data) => {
        this.categories = data;
        this.loading = false;
      },
      error: (e) => {
        console.error('Error fetching categories', e);
        this.loading = false;
      }
    });
  }

  openCreateModal(): void {
    this.newCategory = { name: '', description: '' };
    this.showModal = true;
  }

  closeCreateModal(): void {
    this.showModal = false;
  }

  submitCreateCategory(): void {
    if (!this.newCategory.name) return;

    this.inventoryService.createCategory(this.newCategory).subscribe({
      next: () => {
        this.closeCreateModal();
        this.loadCategories();
      },
      error: (e) => console.error('Error creating category', e)
    });
  }
}
