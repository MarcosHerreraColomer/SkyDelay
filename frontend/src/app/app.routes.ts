import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./features/search/search-page.component').then(m => m.SearchPageComponent) },
  { path: 'historial', loadComponent: () => import('./features/history/history-page.component').then(m => m.HistoryPageComponent) },
  { path: 'admin', loadComponent: () => import('./features/admin/admin.component').then(m => m.AdminComponent) },
  { path: '**', redirectTo: '' },
];
