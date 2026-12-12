import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Categories } from './categories';
import { Category } from './category.service';

const grains: Category = {
  id: 1,
  name: 'Grains',
  active: true,
  createdAt: '2026-12-12T00:00:00Z',
  updatedAt: '2026-12-12T00:00:00Z',
};

describe('Categories', () => {
  let fixture: ComponentFixture<Categories>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Categories],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(Categories);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
  });

  it('shows a loading state and then the category list', () => {
    expect(text()).toContain('Loading categories…');
    expect(text()).toContain('Category Management');

    flushList([grains], 1);

    expect(text()).not.toContain('Loading categories…');
    expect(text()).toContain('Grains');
    expect(text()).toContain('Active');
    expect(text()).toContain('1 category');
  });

  it('shows an empty state when no categories match', () => {
    flushList([], 0);

    expect(text()).toContain('No categories found.');
    expect(text()).toContain('0 categories');
  });

  it('shows a list error', () => {
    const request = expectList();
    request.flush(
      { error: { code: 'INTERNAL_ERROR', message: 'The request could not be completed.' } },
      { status: 500, statusText: 'Error' },
    );
    fixture.detectChanges();

    expect(text()).toContain('The request could not be completed.');
    expect(text()).not.toContain('No categories found.');
  });

  it('creates a category and refreshes the list', () => {
    flushList([], 0);
    click('#add-category');
    fixture.componentInstance.draftName = '  Dairy Products  ';
    fixture.detectChanges();
    submit('#category-name');

    const request = http.expectOne('http://localhost:8080/api/v1/categories');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ name: 'Dairy Products' });
    expect(saveButton().disabled).toBe(true);
    request.flush({ data: { ...grains, id: 4, name: 'Dairy Products' } });
    flushList([{ ...grains, id: 4, name: 'Dairy Products' }], 1);

    expect(text()).toContain('Dairy Products');
    expect(fixture.nativeElement.querySelector('#category-name')).toBeNull();
  });

  it('requires a category name before saving', () => {
    flushList([], 0);
    click('#add-category');
    fixture.componentInstance.draftName = '   ';
    fixture.detectChanges();
    submit('#category-name');

    http.expectNone((call) => call.method === 'POST');
    expect(text()).toContain('Category name is required.');
  });

  it('shows a duplicate-name error from the API', () => {
    flushList([grains], 1);
    click('#add-category');
    fixture.componentInstance.draftName = 'Grains';
    fixture.detectChanges();
    submit('#category-name');

    const request = http.expectOne((call) => call.method === 'POST');
    request.flush(
      { error: { code: 'DUPLICATE_NAME', message: 'A category with this name already exists.' } },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();

    expect(text()).toContain('A category with this name already exists.');
    expect(saveButton().disabled).toBe(false);
  });

  it('renames a category with PATCH', async () => {
    flushList([grains], 1);
    clickEdit();

    const loaded = http.expectOne('http://localhost:8080/api/v1/categories/1');
    expect(loaded.request.method).toBe('GET');
    await fixture.whenStable();
    fixture.detectChanges();
    expect(nameInput().value).toBe('Grains');
    loaded.flush({ data: grains });
    fixture.detectChanges();

    fixture.componentInstance.draftName = 'Rice and grains';
    fixture.detectChanges();
    submit('#category-name');

    const update = http.expectOne('http://localhost:8080/api/v1/categories/1');
    expect(update.request.method).toBe('PATCH');
    expect(update.request.body).toEqual({ name: 'Rice and grains' });
    update.flush({ data: { ...grains, name: 'Rice and grains' } });
    flushList([{ ...grains, name: 'Rice and grains' }], 1);

    expect(text()).toContain('Rice and grains');
  });

  it('asks for confirmation and then deactivates a category', () => {
    flushList([grains], 1);
    click('#deactivate-1');

    expect(text()).toContain('Deactivate Grains?');
    http.expectNone((call) => call.method === 'POST');

    click('#confirm-deactivate');
    const request = http.expectOne('http://localhost:8080/api/v1/categories/1/deactivate');
    expect(request.request.method).toBe('POST');
    request.flush({ data: { ...grains, active: false } });
    flushList([], 0);

    expect(text()).toContain('No categories found.');
  });

  it('shows CATEGORY_IN_USE when deactivation is rejected', () => {
    flushList([grains], 1);
    click('#deactivate-1');
    click('#confirm-deactivate');

    const request = http.expectOne('http://localhost:8080/api/v1/categories/1/deactivate');
    request.flush(
      { error: { code: 'CATEGORY_IN_USE', message: 'Active grocery items still use this category.' } },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();

    expect(text()).toContain('Active grocery items still use this category.');
    expect(fixture.nativeElement.querySelector('#confirm-deactivate')).not.toBeNull();
  });

  it('clears the search text and reloads without it', () => {
    flushList([grains], 1);
    fixture.componentInstance.query = 'bev';
    fixture.detectChanges();
    submit('#category-search');

    const searched = expectList();
    expect(searched.request.params.get('q')).toBe('bev');
    searched.flush({
      data: [grains],
      meta: { page: 0, size: 20, totalElements: 1, totalPages: 1 },
    });
    fixture.detectChanges();

    click('#clear-search');
    expect(fixture.componentInstance.query).toBe('');
    const cleared = expectList();
    expect(cleared.request.params.get('q')).toBeNull();
    cleared.flush({
      data: [grains],
      meta: { page: 0, size: 20, totalElements: 1, totalPages: 1 },
    });
    fixture.detectChanges();

    expect((fixture.nativeElement.querySelector('#clear-search') as HTMLButtonElement).disabled).toBe(true);
  });

  it('saves pasted names through the bulk endpoint and reports skipped names', () => {
    flushList([grains], 1);
    click('#add-many');
    fixture.componentInstance.bulkText = '  Dairy Products  \n\nGrains\n';
    fixture.detectChanges();
    submit('#category-bulk');

    const request = http.expectOne('http://localhost:8080/api/v1/categories/bulk');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ names: ['Dairy Products', 'Grains'] });
    expect((fixture.nativeElement.querySelector('#save-bulk') as HTMLButtonElement).disabled).toBe(true);
    request.flush({
      data: {
        created: [{ ...grains, id: 4, name: 'Dairy Products' }],
        skipped: [{ name: 'Grains', reason: 'DUPLICATE_NAME' }],
      },
    });
    flushList([grains, { ...grains, id: 4, name: 'Dairy Products' }], 2);

    expect(text()).toContain('Added 1 category.');
    expect(text()).toContain('Skipped 1 already saved: Grains.');
    expect(text()).toContain('Dairy Products');
    expect(fixture.nativeElement.querySelector('#category-bulk')).toBeNull();
  });

  it('requires at least one category name for a bulk save', () => {
    flushList([], 0);
    click('#add-many');
    fixture.componentInstance.bulkText = '  \n  ';
    fixture.detectChanges();
    submit('#category-bulk');

    http.expectNone((call) => call.url.endsWith('/categories/bulk'));
    expect(text()).toContain('Enter at least one category name.');
  });

  function text(): string {
    return fixture.nativeElement.textContent as string;
  }

  function expectList() {
    return http.expectOne(
      (call) => call.method === 'GET' && call.url === 'http://localhost:8080/api/v1/categories',
    );
  }

  function flushList(categories: Category[], total: number): void {
    const request = expectList();
    expect(request.request.params.get('active')).toBe('true');
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.get('size')).toBe('20');
    expect(request.request.params.get('sort')).toBe('name');
    request.flush({
      data: categories,
      meta: { page: 0, size: 20, totalElements: total, totalPages: total === 0 ? 0 : 1 },
    });
    fixture.detectChanges();
  }

  function click(selector: string): void {
    const element = fixture.nativeElement.querySelector(selector) as HTMLButtonElement;
    element.click();
    fixture.detectChanges();
  }

  function clickEdit(): void {
    const button = [...fixture.nativeElement.querySelectorAll('button')].find(
      (candidate) => (candidate as HTMLButtonElement).textContent?.trim() === 'Edit',
    ) as HTMLButtonElement;
    button.click();
    fixture.detectChanges();
  }

  function nameInput(): HTMLInputElement {
    return fixture.nativeElement.querySelector('#category-name') as HTMLInputElement;
  }

  function submit(fieldSelector: string): void {
    const field = fixture.nativeElement.querySelector(fieldSelector) as HTMLElement;
    field.closest('form')?.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  function saveButton(): HTMLButtonElement {
    return fixture.nativeElement.querySelector('#save-category') as HTMLButtonElement;
  }
});
