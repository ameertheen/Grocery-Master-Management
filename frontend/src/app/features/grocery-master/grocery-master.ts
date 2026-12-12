import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-grocery-master',
  imports: [PageHeader],
  template: `
    <app-page-header title="Grocery master" />
    <p class="text-secondary">Grocery master management will be added in a later milestone.</p>
  `,
})
export class GroceryMaster {}
