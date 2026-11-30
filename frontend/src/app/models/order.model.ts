export type OrderStatus = 'CREATED' | 'ACTIVATED' | 'IN_PREPARATION' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED';

export interface OrderLine {
  id: string;
  productId: string;
  quantity: number;
  unitPrice: number;
  discount: number;
  totalPrice: number;
}

export interface Order {
  id: string;
  customerId: string;
  orderDate: string;
  deliveryDate?: string;
  deliveryAddress: string;
  status: OrderStatus;
  totalAmount: number;
  orderLines: OrderLine[];
}

export interface CreateOrderLineRequest {
  productId: string;
  quantity: number;
  unitPrice: number;
  discount: number;
}

export interface CreateOrderRequest {
  customerId: string;
  deliveryAddress: string;
  orderLines: CreateOrderLineRequest[];
}
