import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-monthly-planning',
  imports: [PageHeader],
  template: `
    <app-page-header title="Monthly planning" />
    <p class="text-secondary">Monthly grocery plans will be added in a later milestone.</p>
  `,
})
export class MonthlyPlanning {}
