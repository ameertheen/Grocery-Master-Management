import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  readonly links = [
    { path: '/', label: 'Dashboard' },
    { path: '/categories', label: 'Categories' },
    { path: '/grocery', label: 'Grocery master' },
    { path: '/plans', label: 'Monthly planning' },
    { path: '/review', label: 'Essential guardian' },
    { path: '/prices', label: 'Prices' },
    { path: '/budget', label: 'Budget' },
    { path: '/shop', label: 'Shopping' },
    { path: '/purchases', label: 'Purchase history' },
  ];
}
