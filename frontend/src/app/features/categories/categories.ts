import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-categories',
  imports: [PageHeader],
  template: `
    <app-page-header title="Categories" />
    <p class="text-secondary">Category management will be added in a later milestone.</p>
  `,
})
export class Categories {}
