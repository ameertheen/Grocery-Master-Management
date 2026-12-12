import { Component, input } from '@angular/core';

@Component({
  selector: 'app-page-header',
  template: `
    <header class="mb-4">
      <h1 class="h3 mb-1">{{ title() }}</h1>
      @if (subtitle()) {
        <p class="text-secondary mb-0">{{ subtitle() }}</p>
      }
    </header>
  `,
})
export class PageHeader {
  readonly title = input.required<string>();
  readonly subtitle = input<string>();
}
