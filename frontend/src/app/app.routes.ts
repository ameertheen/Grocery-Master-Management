import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
    title: 'Dashboard',
  },
  {
    path: 'categories',
    loadComponent: () => import('./features/categories/categories').then((m) => m.Categories),
    title: 'Category Management',
  },
  {
    path: 'grocery',
    loadComponent: () => import('./features/grocery-master/grocery-master').then((m) => m.GroceryMaster),
    title: 'Grocery master',
  },
  {
    path: 'plans',
    loadComponent: () =>
      import('./features/monthly-planning/monthly-planning').then((m) => m.MonthlyPlanning),
    title: 'Monthly planning',
  },
  {
    path: 'review',
    loadComponent: () =>
      import('./features/essential-guardian/essential-guardian').then((m) => m.EssentialGuardian),
    title: 'Essential Grocery Guardian',
  },
  {
    path: 'prices',
    loadComponent: () =>
      import('./features/price-management/price-management').then((m) => m.PriceManagement),
    title: 'Price management',
  },
  {
    path: 'budget',
    loadComponent: () =>
      import('./features/budget-estimation/budget-estimation').then((m) => m.BudgetEstimation),
    title: 'Budget estimation',
  },
  {
    path: 'shop',
    loadComponent: () => import('./features/shopping-mode/shopping-mode').then((m) => m.ShoppingMode),
    title: 'Shopping',
  },
  {
    path: 'purchases',
    loadComponent: () =>
      import('./features/purchase-history/purchase-history').then((m) => m.PurchaseHistory),
    title: 'Purchase history',
  },
];
