import { WaitTime } from './wait-time';

/** 10:15 on this computer's clock, so the tests work in every time zone. */
export const AT_10_15 = new Date(2026, 0, 13, 10, 15).toISOString();

export function waitTime(changes: Partial<WaitTime> = {}): WaitTime {
  return {
    type: 'cardiologist',
    name: 'Cardiologist',
    status: 'AVAILABLE',
    waitMinutes: 30,
    updatedAt: AT_10_15,
    openingHours: 'Monday to Friday, 08:00-18:00',
    ...changes,
  };
}

export const noTime = { waitMinutes: null, updatedAt: null };

export function textOf(element: Element): string {
  return (element.textContent ?? '').replace(/\s+/g, ' ').trim();
}
