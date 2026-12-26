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
    const [cardiologist, dentist] = await openDashboard();

    expect(textOf(cardiologist)).toContain('Cardiologist 1 hour 30 minutes, 10:15');
    expect([...cardiologist.querySelectorAll('input')].map((field) => field.value)).toEqual(['1', '30']);
    expect(textOf(dentist)).toContain('Dentist No waiting time yet today');
  });

  it('saves 2 hours as 120 minutes', async () => {
    const [cardiologist] = await openDashboard();
    submit(cardiologist, ['2', '0']);
    const request = http.expectOne('/api/wait-times/cardiologist');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ waitMinutes: 120 });
    request.flush(waitTime({ waitMinutes: 120 }));
    harness.detectChanges();

    expect(textOf(cardiologist)).toContain('Saved: 2 hours, 10:15');
  });

  it('refuses a wrong value and sends nothing', async () => {
    const [cardiologist] = await openDashboard();
    submit(cardiologist, ['-5', '0']);

    http.expectNone('/api/wait-times/cardiologist');
    expect(textOf(cardiologist)).toContain('Enter hours from 0 to 10 and minutes from 0 to 59');
  });

  async function openAddForm(): Promise<HTMLFormElement> {
    await openDashboard();
    const plus = [...page().querySelectorAll('button')].find((b) => textOf(b) === '+ Add a new doctor type')!;
    plus.click();
    harness.detectChanges();
    return page().querySelector<HTMLFormElement>('.new-type')!;
  }

  it('adds a new doctor type to the dashboard in alphabetical order', async () => {
    submit(await openAddForm(), ['Allergist']);
    const request = http.expectOne('/api/doctor-types');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ name: 'Allergist' });
    request.flush(waitTime({ type: 'allergist', name: 'Allergist', status: 'NO_DATA', ...noTime }));
    harness.detectChanges();

    expect([...page().querySelectorAll('h2')].map(textOf)).toEqual(['Allergist', 'Cardiologist', 'Dentist']);
    expect(textOf(page())).toContain('Added: Allergist.');
    expect(page().querySelector('.new-type')).toBeNull();
  });

  it('says that a doctor type is already on the list and keeps the form open', async () => {
    submit(await openAddForm(), ['Dentist']);
    http.expectOne('/api/doctor-types').flush(null, { status: 409, statusText: 'Conflict' });
    harness.detectChanges();

    expect(textOf(page())).toContain('This doctor type is already on the list');
    expect(page().querySelector('.new-type')).not.toBeNull();
  });

  it('refuses an empty doctor type and sends nothing', async () => {
    submit(await openAddForm(), ['  ']);

    http.expectNone('/api/doctor-types');
    expect(textOf(page())).toContain('Enter a name with letters');
  });

  it('asks the worker to log in again when the login has ended', async () => {
    const [cardiologist] = await openDashboard();
    submit(cardiologist, ['0', '20']);
    http.expectOne('/api/wait-times/cardiologist').flush(null, NO_LOGIN);

    await vi.waitFor(() => expect(url()).toBe('/staff/login?ended=true'));
    harness.detectChanges();
    expect(textOf(page())).toContain('Please log in again.');
  });
});
