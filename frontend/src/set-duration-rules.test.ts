import assert from 'node:assert/strict';
import test from 'node:test';
import { createSetConfigurations, isSetConfigurationsValid, totalDurationMinutes } from './planner-rules.ts';

test('creates one to three whole-minute set configurations and preserves earlier sets on resize', () => {
  const twoSets = createSetConfigurations(2);
  assert.deepEqual(twoSets, [
    { setNumber: 1, durationMinutes: 60, targetSongCount: 15 },
    { setNumber: 2, durationMinutes: 60, targetSongCount: 15 },
  ]);
  const edited = [{ ...twoSets[0], durationMinutes: 80, targetSongCount: 20 }, twoSets[1]];
  assert.deepEqual(createSetConfigurations(3, edited), [
    { setNumber: 1, durationMinutes: 80, targetSongCount: 20 },
    { setNumber: 2, durationMinutes: 60, targetSongCount: 15 },
    { setNumber: 3, durationMinutes: 60, targetSongCount: 15 },
  ]);
  assert.equal(createSetConfigurations(1, edited).length, 1);
});

test('sums set targets without adding interval time', () => {
  const sets = [60, 30, 90].map((durationMinutes, index) => ({
    setNumber: index + 1, durationMinutes, targetSongCount: 10,
  }));
  assert.equal(totalDurationMinutes(sets), 180);
});

test('validates set count, duration boundaries, ordering, and positive flexible song targets', () => {
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 1, targetSongCount: 1 }]), true);
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 30, targetSongCount: 15 }]), true);
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 80, targetSongCount: 15 }]), true);
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 120, targetSongCount: 15 }]), true);
  assert.equal(isSetConfigurationsValid([]), false);
  assert.equal(isSetConfigurationsValid(Array.from({ length: 4 }, (_, index) => ({ setNumber: index + 1, durationMinutes: 60, targetSongCount: 15 }))), false);
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 0, targetSongCount: 15 }]), false);
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 121, targetSongCount: 15 }]), false);
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 1.5, targetSongCount: 15 }]), false);
  assert.equal(isSetConfigurationsValid([{ setNumber: 2, durationMinutes: 60, targetSongCount: 15 }]), false);
  assert.equal(isSetConfigurationsValid([{ setNumber: 1, durationMinutes: 60, targetSongCount: 0 }]), false);
});
