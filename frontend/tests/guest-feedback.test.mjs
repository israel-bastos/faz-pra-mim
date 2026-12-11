import assert from 'node:assert/strict';
import test from 'node:test';
import { parseGuestDuration, guestSuggestionError } from '../src/guest-feedback.ts';
import { ApiFailure } from '../src/api.ts';

test('duration uses independent whole minute/second fields, with absent duration preserved', () => {
  assert.equal(parseGuestDuration('', ''), null);
  assert.equal(parseGuestDuration('4', '15'), 255);
  assert.equal(parseGuestDuration('', '45'), 45);
  assert.equal(parseGuestDuration('4', ''), 240);
  for (const [minutes, seconds] of [['0','0'], ['-1','2'], ['2','60'], ['1.5','2'], ['2','-1']]) {
    assert.throws(() => parseGuestDuration(minutes, seconds));
  }
});

test('AI errors report known causes and actual library capacity without inventing connection failures', () => {
  assert.match(guestSuggestionError(new TypeError('fetch failed'), 60, 5), /conexão/i);
  assert.match(guestSuggestionError(new ApiFailure('LIBRARY_DURATION_INSUFFICIENT'), 120, 24), /24.*120/);
  assert.match(guestSuggestionError(new ApiFailure('AI_NOT_CONFIGURED'), 60, 5), /configurad/i);
  assert.match(guestSuggestionError(new ApiFailure('AI_CONNECTION_FAILED'), 60, 5), /conexão/i);
  assert.match(guestSuggestionError(new ApiFailure('AI_PROVIDER_UNAVAILABLE'), 60, 5), /serviço/i);
  assert.match(guestSuggestionError(new ApiFailure('AI_SUGGESTION_FAILED'), 60, 5), /válid/i);
  assert.doesNotMatch(guestSuggestionError(new Error('unknown'), 60, 5), /problemas de conexão/i);
});
