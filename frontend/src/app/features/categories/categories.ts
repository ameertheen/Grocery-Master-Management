import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ApiErrorBody } from '../../core/models/api-error';
import { ApiClient } from '../../core/services/api-client';
import { PageHeader } from '../../shared/components/page-header';

export const SAMPLE_CATEGORIES = [
  'Grains & Rice',
  'Pulses & Dals',
  'Spices & Masalas',
  'Oils & Ghee',
  'Dairy Products',
  'Vegetables',
  'Fruits',
  'Snacks',
  'Personal Care',
  'Cleaning Supplies',
];

interface Category {
  id: number;
  name: string;
  active: boolean;
}

interface CategoryPage {
  data: Category[];
  meta: { totalElements: number };
}

interface BulkResult {
  data: {
    created: Category[];
    skipped: { name: string; reason: string }[];
  };
}

@Component({
  selector: 'app-categories',
  imports: [PageHeader, FormsModule],
  template: `
    <app-page-header
      title="Categories"
      subtitle="Add one category, or paste several names and save them together."
    />

    @if (notice()) {
      <div class="alert alert-success" role="status">{{ notice() }}</div>
    }
    @if (errorMessage()) {
      <div class="alert alert-danger" role="alert">{{ errorMessage() }}</div>
    }

    <div class="row g-4">
      <div class="col-lg-5">
        <form class="card" (ngSubmit)="addOne()">
          <div class="card-body">
            <h2 class="h5">Add one category</h2>
            <label class="form-label" for="category-name">Category name</label>
            <input
              id="category-name"
              name="categoryName"
              class="form-control"
              maxlength="80"
              [(ngModel)]="singleName"
              [disabled]="saving()"
            />
            <button class="btn btn-primary mt-3" type="submit" [disabled]="saving()">Add category</button>
          </div>
        </form>

        <form class="card mt-4" (ngSubmit)="addMany()">
          <div class="card-body">
            <h2 class="h5">Add many categories</h2>
            <p class="text-secondary">One name per line. Blank lines are ignored. A name that already exists is skipped.</p>
            <label class="form-label" for="category-bulk">Category names</label>
            <textarea
              id="category-bulk"
              name="categoryBulk"
              class="form-control"
              rows="12"
              [(ngModel)]="bulkText"
              [disabled]="saving()"
            ></textarea>
            <div class="d-flex flex-wrap gap-2 mt-3">
              <button class="btn btn-outline-secondary" type="button" (click)="fillSample()" [disabled]="saving()">
                Fill sample list
              </button>
              <button class="btn btn-primary" type="submit" [disabled]="saving()">Save categories</button>
            </div>
          </div>
        </form>
      </div>

      <div class="col-lg-7">
        <div class="card">
          <div class="card-body">
            <h2 class="h5">Saved categories</h2>
            @if (loading()) {
              <p class="text-secondary mb-0">Loading categories…</p>
            } @else if (categories().length === 0) {
              <p class="text-secondary mb-0">No categories yet.</p>
            } @else {
              <table class="table mb-0">
                <thead>
                  <tr>
                    <th scope="col">Name</th>
                    <th scope="col">Status</th>
                  </tr>
                </thead>
                <tbody>
                  @for (category of categories(); track category.id) {
                    <tr>
                      <td>{{ category.name }}</td>
                      <td>{{ category.active ? 'Active' : 'Inactive' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
              @if (truncated()) {
                <p class="text-secondary mt-3 mb-0">Showing the first 100 categories.</p>
              }
            }
          </div>
        </div>
      </div>
    </div>
  `,
})
export class Categories implements OnInit {
  private readonly api = inject(ApiClient);

  readonly categories = signal<Category[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly notice = signal('');
  readonly errorMessage = signal('');
  readonly truncated = signal(false);

  singleName = '';
  bulkText = '';

  ngOnInit(): void {
    this.load();
  }

  fillSample(): void {
    this.bulkText = SAMPLE_CATEGORIES.join('\n');
  }

  addOne(): void {
    const name = this.singleName.trim();
    if (!name) {
      this.notice.set('');
      this.errorMessage.set('Enter a category name.');
      return;
    }
    this.saving.set(true);
    this.notice.set('');
    this.errorMessage.set('');
    this.api.post<{ data: Category }>('/categories', { name }).subscribe({
      next: (response) => {
        this.singleName = '';
        this.notice.set(`Added ${response.data.name}.`);
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.errorMessage.set(this.readError(error));
      },
    });
  }

  addMany(): void {
    const names = this.bulkText
      .split(/\r?\n/)
      .map((line) => line.trim())
      .filter((line) => line.length > 0);
    if (names.length === 0) {
      this.notice.set('');
      this.errorMessage.set('Enter at least one category name.');
      return;
    }
    this.saving.set(true);
    this.notice.set('');
    this.errorMessage.set('');
    this.api.post<BulkResult>('/categories/bulk', { names }).subscribe({
      next: (response) => {
        this.bulkText = '';
        this.notice.set(this.bulkNotice(response));
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.errorMessage.set(this.readError(error));
      },
    });
  }

  private load(): void {
    this.loading.set(true);
    this.api
      .get<CategoryPage>('/categories', {
        active: 'all',
        size: '100',
        sort: 'name',
        direction: 'asc',
      })
      .subscribe({
        next: (page) => {
          this.categories.set(page.data);
          this.truncated.set(page.meta.totalElements > page.data.length);
          this.loading.set(false);
          this.saving.set(false);
        },
        error: (error: unknown) => {
          this.loading.set(false);
          this.saving.set(false);
          this.errorMessage.set(this.readError(error));
        },
      });
  }

  private bulkNotice(response: BulkResult): string {
    const created = response.data.created.length;
    const skipped = response.data.skipped.length;
    if (created === 0) {
      return 'No new categories. Those names are already saved.';
    }
    const added = created === 1 ? 'Added 1 category.' : `Added ${created} categories.`;
    if (skipped === 0) {
      return added;
    }
    const names = response.data.skipped.map((item) => item.name).join(', ');
    return `${added} Skipped ${skipped} already saved: ${names}.`;
  }

  private readError(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as ApiErrorBody | undefined;
      const fields = body?.error?.fields?.map((field) => field.message).join(' ');
      return fields || body?.error?.message || 'The request could not be completed.';
    }
    return 'The request could not be completed.';
  }
}
