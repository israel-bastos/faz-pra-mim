import assert from 'node:assert/strict';
import test from 'node:test';
import { addGuestSong, importGuestSongs, editGuestSong, applyGuestMetadata, findGuestMatch, compatibleGuestSets } from '../src/guest-workspace.ts';

test('manual corrections prevent imported names from replacing the song and preserve supplied metadata', () => {
  const [song] = importGuestSongs('O Sol,Vitor Kley', []);
  const edited = editGuestSong([song], song.songId, { ...song, title: 'O Sol ao vivo', genre: 'Rock', durationSeconds: 210 })[0];
  const result = applyGuestMetadata(edited, song, { recordingId: 'mbid', title: 'O Sol', artist: 'Vitor Kley' }, { genre: 'Pop', author: 'Autor', durationSeconds: 250 });
  assert.equal(result.title, 'O Sol ao vivo');
  assert.equal(result.genre, 'Rock');
  assert.equal(result.durationSeconds, 210);
  assert.equal(result.musicBrainzRecordingId, null); // stale search cannot link corrected names
  assert.throws(() => editGuestSong([song], song.songId, { ...song, durationSeconds: -1 }));
});

test('metadata review preserves manual fields and applies exact imported names only on approval', () => {
  const [song] = importGuestSongs('o sol,Vitor Kley', []);
  const result = applyGuestMetadata(song, song, { recordingId: 'mbid', title: 'O Sol', artist: 'Vitor Kley' }, { genre: 'Pop', author: null, durationSeconds: 250 });
  assert.equal(song.title, 'o sol');
  assert.equal(result.title, 'O Sol');
  assert.equal(result.durationSeconds, 250);
  const manual = addGuestSong([], { title: 'o sol', artist: 'Vitor Kley', genre: 'Rock' })[0];
  assert.equal(applyGuestMetadata(manual, manual, { recordingId: 'mbid', title: 'O Sol', artist: 'Vitor Kley' }, { genre: 'Pop' }).title, 'o sol');
});

test('matches only the first exact normalized title and artist, never an external song', () => {
  const song = { title: 'Água! Viva', artist: 'Banda A' };
  const candidates = [{ title: 'Outra', artist: 'Banda A' }, { title: 'agua viva', artist: 'banda a', recordingId: 'first' }, { title: 'Água Viva', artist: 'Banda A', recordingId: 'second' }];
  assert.equal(findGuestMatch(song, candidates).recordingId, 'first');
  assert.equal(findGuestMatch(song, candidates.slice(0, 1)), undefined);
});

test('uses search duration for the same recording when lookup omits it, preserving manual duration', () => {
  const [song] = addGuestSong([], { title: 'One', artist: 'U2' });
  const recording = { recordingId: 'one-recording', title: 'One', artist: 'U2', durationSeconds: 276 };
  const metadata = { title: 'One', author: null, genre: null, durationSeconds: null };
  assert.equal(applyGuestMetadata(song, song, recording, metadata).durationSeconds, 276);
  assert.equal(applyGuestMetadata({ ...song, durationSeconds: 300 }, song, recording, metadata).durationSeconds, 300);
  assert.equal(applyGuestMetadata(song, song, { ...recording, durationSeconds: null }, metadata).durationSeconds, null);
});

test('manual stages restrict compatible sets without silently changing the classification', () => {
  assert.deepEqual(compatibleGuestSets(3, 3), [2, 3]);
  assert.deepEqual(compatibleGuestSets(2, 1), []);
  assert.deepEqual(compatibleGuestSets(4, 3), [3]);
  assert.deepEqual(compatibleGuestSets(null, 2), []);
});

test('CSV rejects malformed quotes and empty files and reports physical line numbers atomically', () => {
  for (const source of ['"Song"tail,Artist', 'Song"bad,Artist', '', '  \n']) {
    assert.throws(() => importGuestSongs(source, []));
  }
  assert.throws(() => importGuestSongs('\nSong,Artist\n\ninvalid', []), error => {
    assert.deepEqual(error.invalidLines, [4]);
    return true;
  });
  assert.equal(importGuestSongs('\uFEFF"Song, live",Artist\r\n', [])[0].title, 'Song, live');
});
