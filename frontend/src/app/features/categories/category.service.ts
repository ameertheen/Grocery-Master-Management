import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { ApiClient } from '../../core/services/api-client';

export interface Category {
  id: number;
  name: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CategoryPage {
  data: Category[];
  meta: {
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
  };
}

export interface BulkCategoryResult {
  data: {
    created: Category[];
    skipped: { name: string; reason: string }[];
  };
}

export interface CategoryQuery {
  q: string;
  active: 'true' | 'false' | 'all';
  page: number;
}

@Injectable({ providedIn: 'root' })
export class CategoryService {
  private readonly api = inject(ApiClient);

  list(query: CategoryQuery): Observable<CategoryPage> {
    const params: Record<string, string> = {
      active: query.active,
      page: String(query.page),
      size: '20',
      sort: 'name',
      direction: 'asc',
    };
    const q = query.q.trim();
    if (q) {
      params['q'] = q;
    }
    return this.api.get<CategoryPage>('/categories', params);
  }

  get(id: number): Observable<{ data: Category }> {
    return this.api.get<{ data: Category }>(`/categories/${id}`);
  }

  create(name: string): Observable<{ data: Category }> {
    return this.api.post<{ data: Category }>('/categories', { name });
  }

  createMany(names: string[]): Observable<BulkCategoryResult> {
    return this.api.post<BulkCategoryResult>('/categories/bulk', { names });
  }

  update(id: number, name: string): Observable<{ data: Category }> {
    return this.api.patch<{ data: Category }>(`/categories/${id}`, { name });
  }

  activate(id: number): Observable<{ data: Category }> {
    return this.api.post<{ data: Category }>(`/categories/${id}/activate`, {});
  }

  deactivate(id: number): Observable<{ data: Category }> {
    return this.api.post<{ data: Category }>(`/categories/${id}/deactivate`, {});
  }
}
