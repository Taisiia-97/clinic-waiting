export interface WaitTime {
  type: string;
  name: string;
  status: 'AVAILABLE' | 'NO_DATA' | 'CLOSED';
  waitMinutes: number | null;
  updatedAt: string | null;
  openingHours: string;
}

/** What the patient sees in the colored banner and below it. */
export interface Message {
  color: 'blue' | 'green' | 'red';
  title: string;
  details: string[];
}

const LONGEST_MINUTES = 600;

/** 90 becomes "1 hour 30 minutes". */
export function durationText(totalMinutes: number): string {
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  const parts: string[] = [];
  if (hours > 0) {
    parts.push(hours === 1 ? '1 hour' : `${hours} hours`);
  }
  if (minutes > 0 || hours === 0) {
    parts.push(minutes === 1 ? '1 minute' : `${minutes} minutes`);
  }
  return parts.join(' ');
}

/** For example "10:15". */
export function clockText(updatedAt: string): string {
  return new Date(updatedAt).toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' });
}

export function messageFor(waitTime: WaitTime): Message {
  if (waitTime.status === 'CLOSED') {
    return {
      color: 'red',
      title: 'The clinic is closed now',
      details: [`Opening hours: ${waitTime.openingHours}`],
    };
  }
  if (waitTime.status === 'NO_DATA' || waitTime.waitMinutes === null || waitTime.updatedAt === null) {
    return { color: 'red', title: 'No waiting time yet today', details: ['Please check again later.'] };
  }
  const noWait = waitTime.waitMinutes === 0;
  return {
    color: noWait ? 'green' : 'blue',
    title: noWait ? 'No wait now' : `About ${durationText(waitTime.waitMinutes)}`,
    details: [
      `Last updated today at ${clockText(waitTime.updatedAt)}`,
      'The time can change before you arrive.',
    ],
  };
}

/** Changes the two fields of the staff dashboard to minutes. An empty field counts as 0. */
export function readDuration(hours: string, minutes: string): { minutes: number } | { error: string } {
  const h = hours.trim();
  const m = minutes.trim();
  const isNumber = (text: string) => /^\d*$/.test(text);
  if ((h === '' && m === '') || !isNumber(h) || !isNumber(m) || Number(h) > 10 || Number(m) > 59) {
    return { error: 'Enter hours from 0 to 10 and minutes from 0 to 59' };
  }
  const total = Number(h) * 60 + Number(m);
  return total > LONGEST_MINUTES ? { error: 'The longest time is 10 hours' } : { minutes: total };
}
