import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-dashboard',
  imports: [PageHeader],
  template: `
    <app-page-header title="Dashboard" subtitle="INR (₹)" />
    <div class="card">
      <div class="card-body">
        <p class="mb-0">
          Grocery planning functionality will be added in subsequent milestones.
        </p>
      </div>
    </div>
  `,
})
export class Dashboard {}
