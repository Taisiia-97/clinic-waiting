import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, linkedSignal, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { WaitTimeApi } from './wait-time-api';

@Component({
  imports: [RouterLink],
  selector: 'app-login-page',
  template: `
    <main>
      <p><a routerLink="/">&larr; Patient page</a></p>
      <h1>Log in as worker</h1>
      <form (submit)="logIn($event, username.value, password.value)">
        <p class="error" role="alert">{{ error() }}</p>
        <label for="username">Username</label>
        <input id="username" #username autocomplete="username" autocapitalize="none" />
        <label for="password">Password</label>
        <input id="password" #password type="password" autocomplete="current-password" />
        <button type="submit" class="main">{{ sending() ? 'Logging in...' : 'Log in' }}</button>
      </form>
    </main>
  `,
})
export class LoginPage {
  private readonly api = inject(WaitTimeApi);
  private readonly router = inject(Router);

  /** Set by the dashboard when the login has ended: /staff/login?ended=true */
  readonly ended = input<string>();

  protected readonly error = linkedSignal<string>(() => (this.ended() ? 'Please log in again.' : ''));
  protected readonly sending = signal(false);

  protected logIn(event: Event, username: string, password: string): void {
    event.preventDefault();
    if (this.sending()) {
      return;
    }
    if (!username.trim() || !password) {
      this.error.set('Enter the username and the password.');
      return;
    }
    this.error.set('');
    this.sending.set(true);
    this.api.logIn(username.trim(), password).subscribe({
      next: () => this.router.navigate(['/staff']),
      error: (error: HttpErrorResponse) => {
        this.sending.set(false);
        this.error.set(
          error.status === 401
            ? 'Wrong username or password. Please try again.'
            : "We can't log you in now. Check your internet connection and try again.",
        );
      },
    });
  }
}
