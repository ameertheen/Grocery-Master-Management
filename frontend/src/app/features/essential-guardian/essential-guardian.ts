import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header';

@Component({
  selector: 'app-essential-guardian',
  imports: [PageHeader],
  template: `
    <app-page-header title="Essential Grocery Guardian" />
    <p class="text-secondary">Essential-item review will be added in a later milestone.</p>
  `,
})
export class EssentialGuardian {}
