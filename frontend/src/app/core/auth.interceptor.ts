import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const apiOrigin = new URL(environment.apiUrl).origin;
  const requestUrl = new URL(request.url, environment.apiUrl);
  if (requestUrl.origin !== apiOrigin || !requestUrl.pathname.startsWith('/api/')) {
    return next(request);
  }

  return from(inject(AuthService).getValidToken()).pipe(
    switchMap(token => next(token
      ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : request))
  );
};
