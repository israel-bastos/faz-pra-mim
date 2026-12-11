import { ApiFailure } from './api.ts';
import { ptBR, message } from './i18n/pt-BR.ts';

export function parseGuestDuration(minutes: string, seconds: string): number | null {
  if (!minutes.trim() && !seconds.trim()) return null;
  const whole = (value: string) => !value.trim() || /^\d+$/.test(value.trim());
  if (!whole(minutes) || !whole(seconds)) throw new Error('INVALID_DURATION');
  const total = Number(minutes) * 60 + Number(seconds);
  if (Number(seconds) > 59 || !Number.isSafeInteger(total) || total <= 0) throw new Error('INVALID_DURATION');
  return total;
}

export function guestSuggestionError(failure: unknown, targetMinutes: number, knownMinutes: number): string {
  if (failure instanceof TypeError) return ptBR.guest.connectionFailure;
  if (failure instanceof ApiFailure) {
    if (failure.code === 'LIBRARY_DURATION_INSUFFICIENT') return message(ptBR.guest.libraryInsufficient, {
      known: knownMinutes.toLocaleString(ptBR.locale, { maximumFractionDigits: 1 }), target: targetMinutes,
    });
    return ptBR.domainErrors[failure.code as keyof typeof ptBR.domainErrors] || ptBR.guest.aiUnavailable;
  }
  return ptBR.guest.aiUnavailable;
}
