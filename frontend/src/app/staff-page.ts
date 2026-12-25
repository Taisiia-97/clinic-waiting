import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { WaitTime, clockText, durationText, readDuration } from './wait-time';
import { WaitTimeApi } from './wait-time-api';

interface Row {
  waitTime: WaitTime;
  hours: string;
  minutes: string;
  saved: string;
  error: string;
}

@Component({
  selector: 'app-staff-page',
  styleUrl: './staff-page.css',
  templateUrl: './staff-page.html',
})
export class StaffPage {
  private readonly api = inject(WaitTimeApi);
  private readonly router = inject(Router);

  protected readonly rows = signal<Row[]>([]);
  protected readonly failed = signal(false);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.failed.set(false);
    this.api.getAll().subscribe({
      next: (waitTimes) => this.rows.set(waitTimes.map(toRow)),
      error: () => this.failed.set(true),
    });
  }

  protected save(type: string, hours: string, minutes: string): void {
    const duration = readDuration(hours, minutes);
    if ('error' in duration) {
      this.change(type, { saved: '', error: duration.error });
      return;
    }
    this.change(type, { saved: '', error: '' });
    this.api.update(type, duration.minutes).subscribe({
      next: (waitTime) =>
        this.change(type, {
          waitTime,
          hours,
          minutes,
          saved:
            waitTime.status === 'CLOSED'
              ? "Saved, but patients don't see times while the clinic is closed"
              : `Saved: ${patientsSee(waitTime)}`,
        }),
      error: (error: HttpErrorResponse) => {
        if (error.status === 401) {
          this.router.navigate(['/staff/login'], { queryParams: { ended: true } });
        } else {
          this.change(type, { error: 'Not saved. Please try again.' });
        }
      },
    });
  }

  protected logOut(): void {
    this.api.logOut().subscribe({
      next: () => this.router.navigate(['/']),
      // 401 means that the login has already ended
      error: (error: HttpErrorResponse) =>
        error.status === 401 ? this.router.navigate(['/']) : this.failed.set(true),
    });
  }

  protected patientsSee(waitTime: WaitTime): string {
    return patientsSee(waitTime);
  }

  private change(type: string, changes: Partial<Row>): void {
    this.rows.update((rows) => rows.map((row) => (row.waitTime.type === type ? { ...row, ...changes } : row)));
  }
}

function toRow(waitTime: WaitTime): Row {
  const total = waitTime.waitMinutes;
  return {
    waitTime,
    hours: total === null ? '' : String(Math.floor(total / 60)),
    minutes: total === null ? '' : String(total % 60),
    saved: '',
    error: '',
  };
}

function patientsSee(waitTime: WaitTime): string {
  if (waitTime.status === 'CLOSED') {
    return 'The clinic is closed now';
  }
  if (waitTime.waitMinutes === null || waitTime.updatedAt === null) {
    return 'No waiting time yet today';
  }
  const time = waitTime.waitMinutes === 0 ? 'No wait' : durationText(waitTime.waitMinutes);
  return `${time}, ${clockText(waitTime.updatedAt)}`;
}
