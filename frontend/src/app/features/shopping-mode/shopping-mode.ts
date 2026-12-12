import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-shopping-mode',
  imports: [PageHeader],
  template: `
    <app-page-header title="Shopping" />
    <p class="text-secondary">Shopping mode will be added in a later milestone.</p>
  `,
})
export class ShoppingMode {}
