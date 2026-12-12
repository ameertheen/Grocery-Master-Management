import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-purchase-history',
  imports: [PageHeader],
  template: `
    <app-page-header title="Purchase history" />
    <p class="text-secondary">Purchase history and reports will be added in a later milestone.</p>
  `,
})
export class PurchaseHistory {}
