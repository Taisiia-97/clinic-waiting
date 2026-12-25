import { describe, expect, it } from 'vitest';
import { durationText, readDuration } from './wait-time';

describe('durationText', () => {
  it.each([
    [1, '1 minute'],
    [30, '30 minutes'],
    [60, '1 hour'],
    [90, '1 hour 30 minutes'],
    [120, '2 hours'],
    [600, '10 hours'],
  ])('shows %i minutes as "%s"', (minutes, text) => {
    expect(durationText(minutes)).toBe(text);
  });
});

describe('readDuration', () => {
  it.each([
    ['2', '0', 120],
    ['2', '', 120],
    ['', '45', 45],
    ['1', '30', 90],
    ['0', '0', 0],
    ['10', '0', 600],
  ])('reads "%s" hours and "%s" minutes', (hours, minutes, total) => {
    expect(readDuration(hours, minutes)).toEqual({ minutes: total });
  });

  it.each([
    ['', ''],
    ['-1', '0'],
    ['abc', '5'],
    ['1', '60'],
    ['1.5', ''],
    ['11', ''],
  ])('refuses "%s" hours and "%s" minutes', (hours, minutes) => {
    expect(readDuration(hours, minutes)).toEqual({ error: 'Enter hours from 0 to 10 and minutes from 0 to 59' });
  });

  it('refuses more than 10 hours', () => {
    expect(readDuration('10', '1')).toEqual({ error: 'The longest time is 10 hours' });
  });
});
