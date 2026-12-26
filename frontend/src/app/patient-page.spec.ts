import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { routes } from './app.routes';
import { noTime, textOf, waitTime } from './testing';
import { WaitTime } from './wait-time';

describe('PatientPage', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter(routes, withComponentInputBinding()),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => vi.useRealTimers());

  const page = () => harness.routeNativeElement as HTMLElement;
  const banner = () => page().querySelector('.banner');

  async function settle(ms = 0): Promise<void> {
    await vi.advanceTimersByTimeAsync(ms);
    harness.detectChanges();
  }

  async function open(url: string): Promise<void> {
    await harness.navigateByUrl(url);
    http.expectOne('/api/wait-times').flush([waitTime(), waitTime({ type: 'dentist', name: 'Dentist' })]);
    await settle();
  }

  async function answer(changes: Partial<WaitTime>): Promise<void> {
    http.expectOne('/api/wait-times/cardiologist').flush(waitTime(changes));
    await settle();
  }

  it('starts with a list of doctors and no login', async () => {
    await open('/');

    const options = [...page().querySelectorAll('option')].map(textOf);
    expect(options).toEqual(['Choose a doctor', 'Cardiologist', 'Dentist']);
    expect(page().querySelector('input')).toBeNull();
    expect(banner()).toBeNull();
  });

  it('shows the time right after the patient chooses a doctor', async () => {
    await open('/');
    const list = page().querySelector('select')!;
    list.value = 'cardiologist';
    list.dispatchEvent(new Event('change'));
    // The address changes, the page gets the new doctor, and then it asks for the time
    for (let step = 0; step < 3; step++) {
      await settle(1);
    }
    await answer({ waitMinutes: 90 });

    expect(TestBed.inject(Router).url).toBe('/doctor/cardiologist');
    expect(textOf(banner()!)).toBe('About 1 hour 30 minutes');
    expect(textOf(page())).toContain('Last updated today at 10:15');
    expect(page().querySelector('select')).toBe(list);
  });

  it.each([
    ['zero wait', { waitMinutes: 0 }, 'No wait now', 'green', 'Last updated today at 10:15'],
    ['no data', { status: 'NO_DATA', ...noTime }, 'No waiting time yet today', 'red', 'Please check again later.'],
    ['closed', { status: 'CLOSED', ...noTime }, 'The clinic is closed now', 'red', 'Monday to Friday, 08:00-18:00'],
  ] as [string, Partial<WaitTime>, string, string, string][])(
    'shows a clear message: %s',
    async (_, changes, title, color, detail) => {
      await open('/doctor/cardiologist');
      await answer(changes);

      expect(textOf(banner()!)).toBe(title);
      expect(banner()!.classList).toContain(color);
      expect(textOf(page())).toContain(detail);
    },
  );

  it('asks for a new time every 30 seconds', async () => {
    await open('/doctor/cardiologist');
    await answer({ waitMinutes: 30 });
    await settle(30_000);
    await answer({ waitMinutes: 20 });

    expect(textOf(banner()!)).toBe('About 20 minutes');
  });

  it('hides the old time when there is no connection, and can try again', async () => {
    await open('/doctor/cardiologist');
    await answer({ waitMinutes: 30 });
    await settle(30_000);
    http.expectOne('/api/wait-times/cardiologist').error(new ProgressEvent('error'));
    await settle();

    expect(textOf(banner()!)).toBe("We can't load the waiting time");
    expect(textOf(page())).not.toContain('30 minutes');

    page().querySelector('button')!.click();
    await settle();
    await answer({ waitMinutes: 25 });
    expect(textOf(banner()!)).toBe('About 25 minutes');
  });

  it('goes back to the start for an unknown doctor', async () => {
    await open('/doctor/abc');
    await settle();

    expect(TestBed.inject(Router).url).toBe('/');
    expect(banner()).toBeNull();
  });
});
