export type ProductStatus = 'AVAILABLE' | 'OUT_OF_STOCK' | 'IN_PRODUCTION' | 'DISCONTINUED';

export interface Category {
  id: string;
  name: string;
  description: string;
}

export interface Product {
  id: string;
  name: string;
  price: number;
  quantity: number;
  status: ProductStatus;
  category?: Category;
}

export interface CreateProductRequest {
  name: string;
  price: number;
  quantity: number;
  categoryId: string;
}

export interface CreateCategoryRequest {
  name: string;
  description: string;
}

export interface UpdateStockRequest {
  productId: string;
  quantityDelta: number;
}
