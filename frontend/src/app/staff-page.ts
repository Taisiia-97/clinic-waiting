import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, effect, inject, signal, viewChild } from '@angular/core';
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

  /** The form for a new doctor type. */
  protected readonly adding = signal(false);
  protected readonly sending = signal(false);
  protected readonly addError = signal('');
  protected readonly added = signal('');
  private readonly nameField = viewChild<ElementRef<HTMLInputElement>>('name');

  constructor() {
    this.load();
    // The worker can type at once after a click on the plus button
    effect(() => this.nameField()?.nativeElement.focus());
  }

  protected load(): void {
    this.failed.set(false);
    this.api.getAll().subscribe({
      next: (waitTimes) => this.rows.set(waitTimes.map(toRow)),
      error: () => this.failed.set(true),
    });
  }

  protected openForm(): void {
    this.added.set('');
    this.adding.set(true);
  }

  protected closeForm(): void {
    this.addError.set('');
    this.adding.set(false);
  }

  protected addType(name: string): void {
    if (this.sending()) {
      return;
    }
    if (!/\p{L}/u.test(name)) {
      this.addError.set('Enter a name with letters, for example Surgeon');
      return;
    }
    this.addError.set('');
    this.sending.set(true);
    this.api.addDoctorType(name).subscribe({
      next: (waitTime) => {
        this.sending.set(false);
        this.closeForm();
        this.rows.update((rows) =>
          [...rows, toRow(waitTime)].sort((a, b) => a.waitTime.name.localeCompare(b.waitTime.name)),
        );
        this.added.set(`Added: ${waitTime.name}. Now you can enter its waiting time.`);
      },
      error: (error: HttpErrorResponse) => {
        this.sending.set(false);
        if (error.status === 401) {
          this.askToLogInAgain();
        } else {
          this.addError.set(
            error.status === 409 ? 'This doctor type is already on the list' : 'Not added. Please try again.',
          );
        }
      },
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
          this.askToLogInAgain();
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

  private askToLogInAgain(): void {
    this.router.navigate(['/staff/login'], { queryParams: { ended: true } });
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
