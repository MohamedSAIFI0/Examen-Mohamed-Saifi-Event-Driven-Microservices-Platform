export interface Customer {
  id: string;
  name: string;
  address: string;
  email: string;
  phone: string;
  active: boolean;
}

export interface CreateCustomerRequest {
  name: string;
  address: string;
  email: string;
  phone: string;
}

export interface DomainEventRecord {
  type: string;
  aggregateIdentifier: string;
  payload: any;
  timestamp: string;
}
