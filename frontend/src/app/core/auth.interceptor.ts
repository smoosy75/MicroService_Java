import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';

import { UserService } from './user.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(UserService).token;
  if (!token) return next(req);

  return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};
