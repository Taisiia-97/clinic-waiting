import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { routes } from './app.routes';
import { noTime, textOf, waitTime } from './testing';

const NO_LOGIN = { status: 401, statusText: 'Unauthorized' };

describe('Staff pages', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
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

  const page = () => harness.routeNativeElement as HTMLElement;
  const url = () => TestBed.inject(Router).url;

  function submit(form: Element, values: string[]): void {
    form.querySelectorAll('input').forEach((field, index) => (field.value = values[index]));
    form.dispatchEvent(new Event('submit', { cancelable: true }));
    harness.detectChanges();
  }

  async function answerSession(loggedIn: boolean): Promise<void> {
    const request = await vi.waitFor(() => http.expectOne('/api/session'));
    request.flush(null, loggedIn ? { status: 204, statusText: 'No Content' } : NO_LOGIN);
  }

  async function openDashboard(): Promise<Element[]> {
    const navigation = harness.navigateByUrl('/staff');
    await answerSession(true);
    await navigation;
    http
      .expectOne('/api/wait-times')
      .flush([
        waitTime({ waitMinutes: 90 }),
        waitTime({ type: 'dentist', name: 'Dentist', status: 'NO_DATA', ...noTime }),
      ]);
    harness.detectChanges();
    return [...page().querySelectorAll('form')];
  }

  it('opens the login page when nobody is logged in', async () => {
    const navigation = harness.navigateByUrl('/staff');
    await answerSession(false);
    await navigation;

    expect(url()).toBe('/staff/login');
  });

  it('shows a message for a wrong password', async () => {
    await harness.navigateByUrl('/staff/login');
    submit(page().querySelector('form')!, ['worker', 'wrong']);
    await answerSession(false);
    const login = http.expectOne('/api/login');
    expect(login.request.body.toString()).toBe('username=worker&password=wrong');
    login.flush(null, NO_LOGIN);
    harness.detectChanges();

    expect(textOf(page())).toContain('Wrong username or password. Please try again.');
  });

  it('shows every type with its time in hours and minutes', async () => {
    const [surgeon, dentist] = await openDashboard();

    expect(textOf(surgeon)).toContain('Surgeon 1 hour 30 minutes, 10:15');
    expect([...surgeon.querySelectorAll('input')].map((field) => field.value)).toEqual(['1', '30']);
    expect(textOf(dentist)).toContain('Dentist No waiting time yet today');
  });

  it('saves 2 hours as 120 minutes', async () => {
    const [surgeon] = await openDashboard();
    submit(surgeon, ['2', '0']);
    const request = http.expectOne('/api/wait-times/surgeon');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ waitMinutes: 120 });
    request.flush(waitTime({ waitMinutes: 120 }));
    harness.detectChanges();

    expect(textOf(surgeon)).toContain('Saved: 2 hours, 10:15');
  });

  it('refuses a wrong value and sends nothing', async () => {
    const [surgeon] = await openDashboard();
    submit(surgeon, ['-5', '0']);

    http.expectNone('/api/wait-times/surgeon');
    expect(textOf(surgeon)).toContain('Enter hours from 0 to 10 and minutes from 0 to 59');
  });

  it('asks the worker to log in again when the login has ended', async () => {
    const [surgeon] = await openDashboard();
    submit(surgeon, ['0', '20']);
    http.expectOne('/api/wait-times/surgeon').flush(null, NO_LOGIN);

    await vi.waitFor(() => expect(url()).toBe('/staff/login?ended=true'));
    harness.detectChanges();
    expect(textOf(page())).toContain('Please log in again.');
  });
});
