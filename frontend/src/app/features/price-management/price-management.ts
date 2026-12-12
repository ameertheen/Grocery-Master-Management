import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-price-management',
  imports: [PageHeader],
  template: `
    <app-page-header title="Price management" />
    <p class="text-secondary">Price history will be added in a later milestone.</p>
  `,
})
export class PriceManagement {}
