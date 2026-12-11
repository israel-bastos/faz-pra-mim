import assert from 'node:assert/strict';
import { test } from 'node:test';
import { calculateRepertoireMetrics } from './repertoire-metrics.ts';
import type { RepertoireSnapshot, Song } from './api.ts';

const songs: Song[] = [
  { songId: 'a', title: 'Alpha', artist: '  Banda   X ', author: null, genre: null, durationSeconds: null, musicBrainzRecordingId: null, stage: null },
  { songId: 'b', title: 'Beta', artist: 'banda x', author: null, genre: null, durationSeconds: null, musicBrainzRecordingId: null, stage: null },
  { songId: 'c', title: 'Café', artist: 'Banda Á', author: null, genre: null, durationSeconds: null, musicBrainzRecordingId: null, stage: null },
];
const occurrence = (date: string, ids: string[]): RepertoireSnapshot => ({ snapshotId: date, title: 'Show', createdAt: date, durationMinutes: 60, setCount: 1, genre: null, notes: null, songs: ids.map(songId => ({ songId, title: songId, artist: 'ignored historical label', durationSeconds: null, stage: null, setNumber: 1 })) });

test('counts a song once per occurrence, artists once per occurrence, and only current library songs', () => {
  const metrics = calculateRepertoireMetrics(songs.slice(0, 2), [
    occurrence('2026-01-01T00:00:00Z', ['a', 'a', 'b', 'removed']),
    ...[2, 3, 4, 5].map(day => occurrence(`2026-01-0${day}T00:00:00Z`, ['a'])),
  ]);
  assert.equal(metrics.frequentSongs[0].count, 5);
  assert.equal(metrics.frequentArtists[0].count, 5);
  assert.equal(metrics.frequentArtists[0].songCount, 2);
  assert.equal(metrics.staleSongs.some(item => item.key === 'removed'), false);
  assert.equal(metrics.staleSongs.find(item => item.key === 'a')?.periodicityDays, 1);
});

test('keeps never recorded items first and distinguishes accents while normalizing case and whitespace', () => {
  const metrics = calculateRepertoireMetrics(songs, [occurrence('2026-01-01T00:00:00Z', ['a'])]);
  assert.equal(metrics.staleSongs[0].key, 'b');
  assert.equal(metrics.staleSongs[0].lastAppearance, null);
  assert.equal(metrics.staleArtists[0].label, 'Banda Á');
  assert.equal(metrics.staleArtists[1].label, '  Banda   X ');
  assert.equal(metrics.staleArtists[1].count, 1);
  assert.equal(metrics.staleArtists[1].songCount, 2);
});
