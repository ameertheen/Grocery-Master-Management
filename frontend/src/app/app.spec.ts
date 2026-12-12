import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { App } from './app';
import { routes } from './app.routes';
import { Dashboard } from './features/dashboard/dashboard';
import { Categories } from './features/categories/categories';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('creates the application shell', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('renders the product name', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.navbar-brand')?.textContent).toContain('Smart Grocery Planner');
  });

  it('loads the dashboard route', async () => {
    const harness = await RouterTestingHarness.create();
    const dashboard = await harness.navigateByUrl('/');
    expect(dashboard).toBeInstanceOf(Dashboard);
    expect(harness.routeNativeElement?.textContent).toContain(
      'Grocery planning functionality will be added in subsequent milestones.',
    );
  });

  it('loads a feature placeholder route', async () => {
    const harness = await RouterTestingHarness.create();
    const categories = await harness.navigateByUrl('/categories');
    expect(categories).toBeInstanceOf(Categories);
  });
});
