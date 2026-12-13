import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, InventoryStock } from '../core/api.service';

@Component({
  selector: 'app-inventory',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './inventory.component.html'
})
export class InventoryComponent {
  private readonly api = inject(ApiService);
  skuCode = '';
  restockQuantity = 1;
  stock: InventoryStock | null = null;
  checking = false;
  restocking = false;
  error = '';
  success = '';

  checkStock(): void {
    const sku = this.skuCode.trim();
    if (!sku) return;
    this.checking = true;
    this.error = '';
    this.stock = null;
    this.api.getStock(sku).subscribe({
      next: rows => {
        this.stock = rows[0] ?? null;
        if (!this.stock) this.error = `No inventory record was found for ${sku}.`;
        this.checking = false;
      },
      error: () => {
        this.error = 'Could not check inventory. Verify the gateway and inventory service are running.';
        this.checking = false;
      }
    });
  }

  restock(): void {
    const sku = this.skuCode.trim();
    if (!sku || this.restockQuantity < 0) return;
    this.restocking = true;
    this.error = '';
    this.success = '';
    this.api.restock(sku, this.restockQuantity).subscribe({
      next: () => {
        this.success = `${sku} stock updated successfully.`;
        this.restocking = false;
        this.checkStock();
      },
      error: () => {
        this.error = 'Could not update stock. Verify the SKU, quantity, and your sign-in.';
        this.restocking = false;
      }
    });
  }
}
