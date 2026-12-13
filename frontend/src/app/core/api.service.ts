import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface Product {
  id?: string;
  skuCode: string;
  name: string;
  description: string;
  price: number;
}

export interface InventoryStock {
  skuCode: string;
  availableQuantity: number;
  inStock: boolean;
}

export interface OrderItem {
  skuCode: string;
  quantity: number;
  price: number;
}

export interface OrderResponse {
  orderNumber: number;
  email: string;
  totalAmount: number;
  status: 'PENDING' | 'CONFIRMED' | 'CANCELLED' | string;
  lineItems: Array<{ skuCode: string; quantity: number }>;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly baseUrl = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  getProducts(): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.baseUrl}/api/product`);
  }

  createProduct(product: Omit<Product, 'id'>): Observable<Product> {
    return this.http.post<Product>(`${this.baseUrl}/api/product`, product);
  }

  getStock(skuCode: string): Observable<InventoryStock[]> {
    const params = new HttpParams().set('skuCode', skuCode);
    return this.http.get<InventoryStock[]>(`${this.baseUrl}/api/inventory/check`, { params });
  }

  restock(skuCode: string, quantity: number): Observable<unknown> {
    return this.http.post(`${this.baseUrl}/api/inventory`, { skuCode, quantity });
  }

  placeOrder(email: string, items: OrderItem[]): Observable<OrderResponse> {
    return this.http.post<OrderResponse>(`${this.baseUrl}/api/order`, { email, items });
  }
}
