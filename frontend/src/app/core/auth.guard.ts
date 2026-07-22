import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { UserService } from './user.service';

export const authGuard: CanActivateFn = () => {
  const userService = inject(UserService);
  if (userService.currentUser) return true;

  inject(Router).navigate(['/login']);
  return false;
};
