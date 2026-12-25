import { Routes, UrlMatchResult, UrlSegment } from '@angular/router';
import { PatientPage } from './patient-page';
import { staffGuard } from './staff.guard';

/** Matches "/" and "/doctor/surgeon" with one route, so the page stays open when the doctor changes. */
function patientPage(segments: UrlSegment[]): UrlMatchResult | null {
  if (segments.length === 0) {
    return { consumed: [] };
  }
  if (segments.length === 2 && segments[0].path === 'doctor') {
    return { consumed: segments, posParams: { type: segments[1] } };
  }
  return null;
}

export const routes: Routes = [
  { matcher: patientPage, component: PatientPage },
  {
    path: 'staff/login',
    loadComponent: () => import('./login-page').then((file) => file.LoginPage),
  },
  {
    path: 'staff',
    canActivate: [staffGuard],
    loadComponent: () => import('./staff-page').then((file) => file.StaffPage),
  },
  { path: '**', redirectTo: '' },
];
