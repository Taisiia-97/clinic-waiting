import { DOCUMENT } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { Subject, catchError, filter, fromEvent, map, merge, of, retry, startWith, switchMap, timeout, timer } from 'rxjs';
import { WaitTime, messageFor } from './wait-time';
import { WaitTimeApi } from './wait-time-api';

const REFRESH_MS = 30_000;
const TIMEOUT_MS = 10_000;

type State = 'nothing-chosen' | 'loading' | 'failed' | WaitTime;

@Component({
  imports: [RouterLink],
  selector: 'app-patient-page',
  styleUrl: './patient-page.css',
  templateUrl: './patient-page.html',
})
export class PatientPage {
  private readonly api = inject(WaitTimeApi);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);
  private readonly tryAgain = new Subject<void>();
  private readonly listFailed = signal(false);

  /** The chosen type of doctor, from the address /doctor/:type. */
  readonly type = input<string>();

  protected readonly doctors = signal<WaitTime[]>([]);

  private readonly state = toSignal(
    toObservable(this.type).pipe(switchMap((type) => (type ? this.watch(type) : of<State>('nothing-chosen')))),
    { initialValue: 'nothing-chosen' as State },
  );

  protected readonly failed = computed(() => this.listFailed() || this.state() === 'failed');
  protected readonly loading = computed(() => this.state() === 'loading');
  protected readonly message = computed(() => {
    const state = this.state();
    return typeof state === 'string' ? null : messageFor(state);
  });

  constructor() {
    this.api
      .getAll()
      .pipe(
        timeout(TIMEOUT_MS),
        retry({
          delay: () => {
            this.listFailed.set(true);
            return merge(timer(REFRESH_MS), this.tryAgain);
          },
        }),
        takeUntilDestroyed(),
      )
      .subscribe((doctors) => {
        this.listFailed.set(false);
        this.doctors.set(doctors);
        if (this.type() && !doctors.some((doctor) => doctor.type === this.type())) {
          this.choose('');
        }
      });
  }

  protected choose(type: string): void {
    this.router.navigate(type ? ['/doctor', type] : ['/']);
  }

  protected retry(): void {
    this.tryAgain.next();
  }

  /** Loads the time now, every 30 seconds, and when the patient comes back to the page. */
  private watch(type: string) {
    const pageIsVisible = () => this.document.visibilityState === 'visible';
    return merge(timer(0, REFRESH_MS), fromEvent(this.document, 'visibilitychange'), this.tryAgain).pipe(
      filter(pageIsVisible),
      switchMap(() =>
        this.api.getOne(type).pipe(
          timeout(TIMEOUT_MS),
          map((waitTime): State => waitTime),
          // The old time is hidden, because it could be wrong
          catchError(() => of<State>('failed')),
        ),
      ),
      startWith<State>('loading'),
    );
  }
}
