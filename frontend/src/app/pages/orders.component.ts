import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, OrderItem, OrderResponse, Product } from '../core/api.service';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-orders',
  standalone: true,
  imports: [CurrencyPipe, FormsModule],
  templateUrl: './orders.component.html'
})
export class OrdersComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  products: Product[] = [];
  cart: OrderItem[] = [];
  quantities: Record<string, number> = {};
  email = '';
  loading = false;
  submitting = false;
  error = '';
  result: OrderResponse | null = null;

  ngOnInit(): void {
    this.email = this.auth.email();
    this.loading = true;
    this.api.getProducts().subscribe({
      next: products => {
        this.products = products;
        this.loading = false;
      },
      error: () => {
        this.error = 'Could not load products. Check that the gateway and product service are running.';
        this.loading = false;
      }
    });
  }

  addToCart(product: Product): void {
    const quantity = Math.max(1, Number(this.quantities[product.skuCode] ?? 1));
    const existing = this.cart.find(item => item.skuCode === product.skuCode);
    if (existing) {
      existing.quantity += quantity;
    } else {
      this.cart = [...this.cart, { skuCode: product.skuCode, quantity, price: product.price }];
    }
    this.quantities[product.skuCode] = 1;
    this.result = null;
    this.error = '';
  }

  removeFromCart(skuCode: string): void {
    this.cart = this.cart.filter(item => item.skuCode !== skuCode);
  }

  setQuantity(skuCode: string, value: number): void {
    const item = this.cart.find(row => row.skuCode === skuCode);
    if (item) item.quantity = Math.max(1, Math.floor(Number(value) || 1));
  }

  get total(): number {
    return this.cart.reduce((sum, item) => sum + item.price * item.quantity, 0);
  }

  submitOrder(): void {
    if (!this.email.trim() || this.cart.length === 0) return;
    this.submitting = true;
    this.error = '';
    this.result = null;
    this.api.placeOrder(this.email.trim(), this.cart).subscribe({
      next: response => {
        this.result = response;
        this.cart = [];
        this.submitting = false;
      },
      error: (error: unknown) => {
        const response = this.orderFromError(error);
        if (response) {
          this.result = response;
          this.cart = [];
        } else {
          this.error = 'Order could not be completed. Check your stock, payment details, and sign-in.';
        }
        this.submitting = false;
      }
    });
  }

  private orderFromError(error: unknown): OrderResponse | null {
    if (!(error instanceof HttpErrorResponse) || typeof error.error !== 'object' || error.error === null) {
      return null;
    }
    const body = error.error as Partial<OrderResponse>;
    if (typeof body.orderNumber !== 'number' || typeof body.status !== 'string') {
      return null;
    }
    return body as OrderResponse;
  }
}
