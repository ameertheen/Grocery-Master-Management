import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Categories, SAMPLE_CATEGORIES } from './categories';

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
    flushList([]);
  });

  afterEach(() => {
    http.verify();
  });

  it('shows a single-name form and a bulk form', () => {
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Add one category');
    expect(text).toContain('Add many categories');
    expect(text).toContain('No categories yet.');
  });

  it('adds one category through the form', () => {
    fixture.componentInstance.singleName = 'Dairy Products';
    fixture.detectChanges();
    submit('#category-name');

    const request = http.expectOne('http://localhost:8080/api/v1/categories');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ name: 'Dairy Products' });
    request.flush({
      data: { id: 1, name: 'Dairy Products', active: true, createdAt: '', updatedAt: '' },
    });
    flushList([{ id: 1, name: 'Dairy Products', active: true }]);

    expect(fixture.nativeElement.textContent).toContain('Added Dairy Products.');
    expect(fixture.nativeElement.textContent).toContain('Dairy Products');
  });

  it('saves pasted names together', () => {
    fixture.componentInstance.fillSample();
    fixture.detectChanges();
    submit('#category-bulk');

    const request = http.expectOne('http://localhost:8080/api/v1/categories/bulk');
    expect(request.request.body).toEqual({ names: SAMPLE_CATEGORIES });
    request.flush({
      data: {
        created: SAMPLE_CATEGORIES.map((name, index) => ({ id: index + 1, name, active: true })),
        skipped: [],
      },
    });
    flushList(SAMPLE_CATEGORIES.map((name, index) => ({ id: index + 1, name, active: true })));

    expect(fixture.nativeElement.textContent).toContain('Added 10 categories.');
    expect(fixture.nativeElement.textContent).toContain('Grains & Rice');
    expect(fixture.nativeElement.textContent).toContain('Cleaning Supplies');
  });

  function submit(fieldSelector: string): void {
    const field = fixture.nativeElement.querySelector(fieldSelector) as HTMLElement;
    field.closest('form')?.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  function flushList(categories: { id: number; name: string; active: boolean }[]): void {
    const request = http.expectOne(
      (call) => call.method === 'GET' && call.url === 'http://localhost:8080/api/v1/categories',
    );
    expect(request.request.params.get('active')).toBe('all');
    request.flush({
      data: categories,
      meta: { page: 0, size: 100, totalElements: categories.length, totalPages: categories.length ? 1 : 0 },
    });
    fixture.detectChanges();
  }
});
