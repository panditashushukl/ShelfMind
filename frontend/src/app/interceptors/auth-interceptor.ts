import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const token = localStorage.getItem('auth_token');

  const publicGetEndpoints = [
    '/api/v1/books',
    '/api/v1/comments',
    '/api/v1/ratings',
    '/api/v1/features',
    '/api/v1/version'
  ];

  const alwaysPublicEndpoints = [
    '/api/v1/auth/signin',
    '/api/v1/auth/signup',
    '/api/v1/auth/refresh',
    '/api/v1/auth/refreshToken'
  ];

  const getPathname = (url: string): string => {
    try {
      return new URL(url).pathname;
    } catch {
      return url.split('?')[0];
    }
  };

  const pathname = getPathname(req.url);

  const isOwnedBooksEndpoint = pathname === '/api/v1/books/mine';
  const isPublicGet = req.method === 'GET' && !isOwnedBooksEndpoint &&
    publicGetEndpoints.some(endpoint => pathname.startsWith(endpoint));

  const isAlwaysPublic = alwaysPublicEndpoints.some(endpoint =>
    pathname.includes(endpoint)
  );

  if (token && !isPublicGet && !isAlwaysPublic && !isTokenExpired(token)) {
    req = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
  }

  if (token && isTokenExpired(token)) {
    localStorage.removeItem('auth_token');
    localStorage.removeItem('username');
  }

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        localStorage.removeItem('auth_token');
        localStorage.removeItem('username');

        const currentUrl = router.url;
        if (!currentUrl.includes('/login') && !currentUrl.includes('/signup')) {
          router.navigate(['/login']);
        }
      }
      return throwError(() => error);
    })
  );
};

function isTokenExpired(token: string): boolean {
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    const exp = payload.exp * 1000;
    return exp <= Date.now();
  } catch {
    return true;
  }
}
