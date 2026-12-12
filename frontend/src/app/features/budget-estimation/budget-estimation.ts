import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-budget-estimation',
  imports: [PageHeader],
  template: `
    <app-page-header title="Budget estimation" />
    <p class="text-secondary">Budget estimation will be added in a later milestone.</p>
  `,
})
export class BudgetEstimation {}
