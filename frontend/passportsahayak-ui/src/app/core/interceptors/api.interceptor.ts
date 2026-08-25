import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { RoleService } from '../services/role.service';

export const apiInterceptor: HttpInterceptorFn = (req, next) => {
  const roleService = inject(RoleService);
  const role = roleService.currentRole();
  
  const authReq = req.clone({
    headers: req.headers.set('X-User-Role', role)
  });
  
  return next(authReq);
};
