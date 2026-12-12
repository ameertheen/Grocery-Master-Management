import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';

import { ApiErrorBody } from '../../core/models/api-error';
import { PageHeader } from '../../shared/components/page-header';
import { Category, CategoryService } from './category.service';

@Component({
  selector: 'app-categories',
  imports: [PageHeader, FormsModule],
  template: `
    <app-page-header
      title="Category Management"
      subtitle="Add one category or paste several names, then rename and activate them."
    />

    @if (notice()) {
      <div class="alert alert-success" role="status">{{ notice() }}</div>
    }

    <div class="card">
      <div class="card-body">
        <div class="d-flex flex-wrap gap-3 justify-content-between align-items-end mb-3">
          <form class="d-flex flex-wrap gap-2 align-items-end" (ngSubmit)="search()">
            <div>
              <label class="form-label" for="category-search">Search</label>
              <input
                id="category-search"
                name="categorySearch"
                class="form-control"
                maxlength="80"
                [(ngModel)]="query"
                [disabled]="loading()"
              />
            </div>
            <div>
              <label class="form-label" for="category-status">Status</label>
              <select
                id="category-status"
                name="categoryStatus"
                class="form-select"
                [(ngModel)]="status"
                (ngModelChange)="statusChanged()"
                [disabled]="loading()"
              >
                <option value="true">Active</option>
                <option value="false">Inactive</option>
                <option value="all">All</option>
              </select>
            </div>
            <button class="btn btn-outline-secondary" type="submit" [disabled]="loading()">Search</button>
            <button
              id="clear-search"
              class="btn btn-outline-secondary"
              type="button"
              (click)="clearSearch()"
              [disabled]="loading() || !query.trim()"
            >
              Clear
            </button>
          </form>
          <div class="d-flex flex-wrap gap-2">
            <button id="add-many" class="btn btn-outline-primary" type="button" (click)="openBulk()">
              Add many
            </button>
            <button id="add-category" class="btn btn-primary" type="button" (click)="openCreate()">
              Add Category
            </button>
          </div>
        </div>

        @if (loading()) {
          <p class="text-secondary mb-0" role="status">Loading categories…</p>
        } @else if (listError()) {
          <div class="alert alert-danger mb-0" role="alert">{{ listError() }}</div>
        } @else if (categories().length === 0) {
          <p class="text-secondary mb-0">No categories found.</p>
          <p class="text-secondary mb-0">{{ totalLabel() }}</p>
        } @else {
          <div class="table-responsive">
            <table class="table align-middle mb-0">
              <thead>
                <tr>
                  <th scope="col">Name</th>
                  <th scope="col">Status</th>
                  <th scope="col" class="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (category of categories(); track category.id) {
                  <tr>
                    <td>{{ category.name }}</td>
                    <td>
                      @if (category.active) {
                        <span class="badge text-bg-success">Active</span>
                      } @else {
                        <span class="badge text-bg-secondary">Inactive</span>
                      }
                    </td>
                    <td class="text-end">
                      <div class="d-inline-flex flex-wrap gap-2 justify-content-end">
                        <button
                          class="btn btn-sm btn-outline-secondary"
                          type="button"
                          (click)="openEdit(category)"
                          [disabled]="saving()"
                        >
                          Edit
                        </button>
                        @if (category.active) {
                          <button
                            class="btn btn-sm btn-outline-danger"
                            type="button"
                            [attr.id]="'deactivate-' + category.id"
                            (click)="requestDeactivate(category)"
                            [disabled]="saving()"
                          >
                            Deactivate
                          </button>
                        } @else {
                          <button
                            class="btn btn-sm btn-outline-primary"
                            type="button"
                            [attr.id]="'activate-' + category.id"
                            (click)="activate(category)"
                            [disabled]="saving()"
                          >
                            Activate
                          </button>
                        }
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
          <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3">
            <p class="mb-0 text-secondary">{{ totalLabel() }}</p>
            <div class="btn-group" role="group" aria-label="Pagination">
              <button
                class="btn btn-outline-secondary"
                type="button"
                (click)="previousPage()"
                [disabled]="page() === 0 || loading()"
              >
                Previous
              </button>
              <button class="btn btn-outline-secondary" type="button" disabled>
                Page {{ page() + 1 }} of {{ totalPages() }}
              </button>
              <button
                class="btn btn-outline-secondary"
                type="button"
                (click)="nextPage()"
                [disabled]="page() + 1 >= totalPages() || loading()"
              >
                Next
              </button>
            </div>
          </div>
        }
      </div>
    </div>

    @if (editor()) {
      <div class="modal-backdrop fade show"></div>
      <div
        class="modal fade show d-block"
        tabindex="-1"
        role="dialog"
        aria-modal="true"
        aria-labelledby="category-editor-title"
      >
        <div class="modal-dialog">
          <form class="modal-content" (ngSubmit)="save()">
            <div class="modal-header">
              <h2 id="category-editor-title" class="modal-title h5">
                {{ editor() === 'create' ? 'Add category' : 'Rename category' }}
              </h2>
              <button class="btn-close" type="button" aria-label="Close" (click)="closeEditor()" [disabled]="saving()"></button>
            </div>
            <div class="modal-body">
              @if (formError()) {
                <div class="alert alert-danger" role="alert">{{ formError() }}</div>
              }
              <label class="form-label" for="category-name">Category name</label>
              <input
                id="category-name"
                name="categoryName"
                class="form-control"
                maxlength="80"
                [(ngModel)]="draftName"
                [disabled]="saving()"
              />
              <div class="form-text">Required. Maximum 80 characters.</div>
            </div>
            <div class="modal-footer">
              <button class="btn btn-outline-secondary" type="button" (click)="closeEditor()" [disabled]="saving()">
                Cancel
              </button>
              <button id="save-category" class="btn btn-primary" type="submit" [disabled]="saving()">
                {{ saving() ? 'Saving…' : 'Save' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }

    @if (bulkOpen()) {
      <div class="modal-backdrop fade show"></div>
      <div
        class="modal fade show d-block"
        tabindex="-1"
        role="dialog"
        aria-modal="true"
        aria-labelledby="bulk-title"
      >
        <div class="modal-dialog">
          <form class="modal-content" (ngSubmit)="saveBulk()">
            <div class="modal-header">
              <h2 id="bulk-title" class="modal-title h5">Add many categories</h2>
              <button class="btn-close" type="button" aria-label="Close" (click)="closeBulk()" [disabled]="saving()"></button>
            </div>
            <div class="modal-body">
              @if (formError()) {
                <div class="alert alert-danger" role="alert">{{ formError() }}</div>
              }
              <label class="form-label" for="category-bulk">Category names</label>
              <textarea
                id="category-bulk"
                name="categoryBulk"
                class="form-control"
                rows="8"
                [(ngModel)]="bulkText"
                [disabled]="saving()"
              ></textarea>
              <div class="form-text">One name per line. Blank lines are ignored. A name that already exists is skipped.</div>
            </div>
            <div class="modal-footer">
              <button class="btn btn-outline-secondary" type="button" (click)="closeBulk()" [disabled]="saving()">
                Cancel
              </button>
              <button id="save-bulk" class="btn btn-primary" type="submit" [disabled]="saving()">
                {{ saving() ? 'Saving…' : 'Save categories' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }

    @if (pendingDeactivation(); as category) {
      <div class="modal-backdrop fade show"></div>
      <div
        class="modal fade show d-block"
        tabindex="-1"
        role="dialog"
        aria-modal="true"
        aria-labelledby="deactivate-title"
      >
        <div class="modal-dialog">
          <div class="modal-content">
            <div class="modal-header">
              <h2 id="deactivate-title" class="modal-title h5">Deactivate {{ category.name }}?</h2>
              <button class="btn-close" type="button" aria-label="Close" (click)="cancelDeactivate()" [disabled]="saving()"></button>
            </div>
            <div class="modal-body">
              @if (actionError()) {
                <div class="alert alert-danger" role="alert">{{ actionError() }}</div>
              }
              <p class="mb-0">
                The category stays saved and is hidden from the active list. Deactivate or move its grocery items first
                if any are still active.
              </p>
            </div>
            <div class="modal-footer">
              <button class="btn btn-outline-secondary" type="button" (click)="cancelDeactivate()" [disabled]="saving()">
                Cancel
              </button>
              <button
                id="confirm-deactivate"
                class="btn btn-danger"
                type="button"
                (click)="confirmDeactivate()"
                [disabled]="saving()"
              >
                {{ saving() ? 'Saving…' : 'Deactivate' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    }
  `,
})
export class Categories implements OnInit {
  private readonly categoriesApi = inject(CategoryService);
  private readonly destroyRef = inject(DestroyRef);
  private listRequest = 0;

  readonly categories = signal<Category[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly listError = signal('');
  readonly formError = signal('');
  readonly actionError = signal('');
  readonly page = signal(0);
  readonly totalElements = signal(0);
  readonly totalPages = signal(0);
  readonly notice = signal('');
  readonly editor = signal<'create' | 'edit' | null>(null);
  readonly bulkOpen = signal(false);
  readonly pendingDeactivation = signal<Category | null>(null);

  query = '';
  status: 'true' | 'false' | 'all' = 'true';
  draftName = '';
  bulkText = '';
  private editingId: number | null = null;

  ngOnInit(): void {
    this.load();
  }

  search(): void {
    this.page.set(0);
    this.load();
  }

  clearSearch(): void {
    if (!this.query.trim()) {
      return;
    }
    this.query = '';
    this.page.set(0);
    this.load();
  }

  statusChanged(): void {
    this.page.set(0);
    this.load();
  }

  previousPage(): void {
    if (this.page() === 0) {
      return;
    }
    this.page.update((current) => current - 1);
    this.load();
  }

  nextPage(): void {
    if (this.page() + 1 >= this.totalPages()) {
      return;
    }
    this.page.update((current) => current + 1);
    this.load();
  }

  openCreate(): void {
    this.editor.set('create');
    this.editingId = null;
    this.draftName = '';
    this.formError.set('');
  }

  openBulk(): void {
    this.bulkOpen.set(true);
    this.bulkText = '';
    this.formError.set('');
  }

  closeBulk(): void {
    if (this.saving()) {
      return;
    }
    this.bulkOpen.set(false);
    this.formError.set('');
  }

  saveBulk(): void {
    const names = this.bulkText
      .split(/\r?\n/)
      .map((line) => line.trim().replace(/\s+/g, ' '))
      .filter((line) => line.length > 0);
    if (names.length === 0) {
      this.formError.set('Enter at least one category name.');
      return;
    }
    if (names.length > 100) {
      this.formError.set('Enter at most 100 category names.');
      return;
    }
    const tooLong = names.findIndex((name) => [...name].length > 80);
    if (tooLong >= 0) {
      this.formError.set(`Line ${tooLong + 1} must be at most 80 characters.`);
      return;
    }
    if (this.saving()) {
      return;
    }
    this.saving.set(true);
    this.formError.set('');
    this.categoriesApi
      .createMany(names)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.saving.set(false);
          this.bulkOpen.set(false);
          this.bulkText = '';
          this.notice.set(this.bulkNotice(response.data.created.length, response.data.skipped));
          this.load();
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.formError.set(this.readError(error));
        },
      });
  }

  openEdit(category: Category): void {
    this.editor.set('edit');
    this.editingId = category.id;
    this.draftName = category.name;
    this.formError.set('');
    this.categoriesApi
      .get(category.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          if (this.editingId === category.id) {
            this.draftName = response.data.name;
          }
        },
        error: (error: unknown) => {
          if (this.editingId === category.id) {
            this.formError.set(this.readError(error));
          }
        },
      });
  }

  closeEditor(): void {
    if (this.saving()) {
      return;
    }
    this.editor.set(null);
    this.editingId = null;
    this.formError.set('');
  }

  save(): void {
    const name = this.draftName.trim().replace(/\s+/g, ' ');
    if (!name) {
      this.formError.set('Category name is required.');
      return;
    }
    if ([...name].length > 80) {
      this.formError.set('Category name must be at most 80 characters.');
      return;
    }
    if (this.saving()) {
      return;
    }
    this.saving.set(true);
    this.formError.set('');
    const request =
      this.editor() === 'edit' && this.editingId !== null
        ? this.categoriesApi.update(this.editingId, name)
        : this.categoriesApi.create(name);
    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.saving.set(false);
        this.editor.set(null);
        this.editingId = null;
        this.draftName = '';
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.formError.set(this.readError(error));
      },
    });
  }

  requestDeactivate(category: Category): void {
    this.pendingDeactivation.set(category);
    this.actionError.set('');
  }

  cancelDeactivate(): void {
    if (this.saving()) {
      return;
    }
    this.pendingDeactivation.set(null);
    this.actionError.set('');
  }

  confirmDeactivate(): void {
    const category = this.pendingDeactivation();
    if (!category || this.saving()) {
      return;
    }
    this.saving.set(true);
    this.actionError.set('');
    this.categoriesApi
      .deactivate(category.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.pendingDeactivation.set(null);
          this.load();
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.actionError.set(this.readError(error));
        },
      });
  }

  activate(category: Category): void {
    if (this.saving()) {
      return;
    }
    this.saving.set(true);
    this.categoriesApi
      .activate(category.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.load();
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.listError.set(this.readError(error));
        },
      });
  }

  totalLabel(): string {
    const total = this.totalElements();
    return total === 1 ? '1 category' : `${total} categories`;
  }

  private load(): void {
    const requestId = ++this.listRequest;
    this.loading.set(true);
    this.listError.set('');
    this.categoriesApi
      .list({ q: this.query, active: this.status, page: this.page() })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (page) => {
          if (requestId !== this.listRequest) {
            return;
          }
          this.categories.set(page.data);
          this.totalElements.set(page.meta.totalElements);
          this.totalPages.set(page.meta.totalPages);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          if (requestId !== this.listRequest) {
            return;
          }
          this.categories.set([]);
          this.totalElements.set(0);
          this.totalPages.set(0);
          this.loading.set(false);
          this.listError.set(this.readError(error));
        },
      });
  }

  private bulkNotice(created: number, skipped: { name: string }[]): string {
    if (created === 0) {
      return 'No new categories. Those names are already saved.';
    }
    const added = created === 1 ? 'Added 1 category.' : `Added ${created} categories.`;
    if (skipped.length === 0) {
      return added;
    }
    const names = skipped.map((item) => item.name).join(', ');
    const skippedLabel = skipped.length === 1 ? '1 already saved' : `${skipped.length} already saved`;
    return `${added} Skipped ${skippedLabel}: ${names}.`;
  }

  private readError(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as ApiErrorBody | undefined;
      const code = body?.error?.code;
      if (code === 'CATEGORY_IN_USE') {
        return body?.error?.message || 'Active grocery items still use this category. Move or deactivate those items first.';
      }
      if (code === 'DUPLICATE_NAME') {
        return body?.error?.message || 'A category with this name already exists.';
      }
      const fields = body?.error?.fields?.map((field) => field.message).filter(Boolean).join(' ');
      return fields || body?.error?.message || 'The request could not be completed.';
    }
    return 'The request could not be completed.';
  }
}
