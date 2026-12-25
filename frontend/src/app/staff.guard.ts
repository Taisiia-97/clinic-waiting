import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { WaitTimeApi } from './wait-time-api';

/** Opens the dashboard only for a logged-in worker. */
export const staffGuard: CanActivateFn = () => {
  const loginPage = inject(Router).parseUrl('/staff/login');
  return inject(WaitTimeApi)
    .checkSession()
    .pipe(
      map(() => true),
      catchError(() => of(loginPage)),
    );
};
