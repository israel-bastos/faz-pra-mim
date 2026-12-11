import test from 'node:test';
import assert from 'node:assert/strict';
import { assignedSet, isShowDurationValid, reorderItem } from '../src/planner-rules.ts';

test('accepts only whole played durations from 60 through 180 minutes', () => {
  for (const value of ['60', '90', '180']) assert.equal(isShowDurationValid(value), true);
  for (const value of ['', '59', '181', '90.5', '1e2', 'abc']) assert.equal(isShowDurationValid(value), false);
});

test('reorders a planned track without mutating the source list', () => {
  const songs = ['first', 'second', 'third'];
  assert.deepEqual(reorderItem(songs, 1, -1), ['second', 'first', 'third']);
  assert.deepEqual(songs, ['first', 'second', 'third']);
  assert.deepEqual(reorderItem(songs, 0, -1), songs);
});

test('assigns tracks to one set without a break and clamps to the chosen set count', () => {
  assert.equal(assignedSet(3, false, 2), 1);
  assert.equal(assignedSet(3, true, 2), 2);
  assert.equal(assignedSet(2, true, 3), 2);
});
