import { Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Product } from '../core/api.service';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CurrencyPipe, FormsModule],
  templateUrl: './products.component.html'
})
export class ProductsComponent implements OnInit {
  private readonly api = inject(ApiService);
  products: Product[] = [];
  loading = false;
  saving = false;
  error = '';
  success = '';
  form = { skuCode: '', name: '', description: '', price: 0 };

  ngOnInit(): void {
    this.loadProducts();
  }

  loadProducts(): void {
    this.loading = true;
    this.error = '';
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

  createProduct(): void {
    this.saving = true;
    this.error = '';
    this.success = '';
    this.api.createProduct(this.form).subscribe({
      next: product => {
        this.products = [product, ...this.products.filter(item => item.skuCode !== product.skuCode)];
        this.form = { skuCode: '', name: '', description: '', price: 0 };
        this.success = `${product.name} was added to the catalog.`;
        this.saving = false;
      },
      error: () => {
        this.error = 'Could not create the product. Verify the details and your sign-in, then try again.';
        this.saving = false;
      }
    });
  }
}
