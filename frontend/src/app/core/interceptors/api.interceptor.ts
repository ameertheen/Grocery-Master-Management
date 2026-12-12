import { HttpInterceptorFn } from '@angular/common/http';

export const apiInterceptor: HttpInterceptorFn = (request, next) => {
  const headers = request.headers.set('Accept', 'application/json');
  return next(request.clone({ headers }));
};
