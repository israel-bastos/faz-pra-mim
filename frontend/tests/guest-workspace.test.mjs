import assert from 'node:assert/strict';
import test from 'node:test';
import { addGuestSong, importGuestSongs } from '../src/guest-workspace.ts';

test('adds a song only to the supplied in-memory collection', () => {
  const original = [];
  const result = addGuestSong(original, { title: 'O Sol', artist: 'Vitor Kley' });

  assert.equal(result.length, 1);
  assert.equal(result[0].title, 'O Sol');
  assert.notEqual(result, original);
});

test('imports quoted two-column CSV and ignores duplicate titles case-insensitively', () => {
  const songs = importGuestSongs('"O Sol, Ao Vivo", Vitor Kley\n"o sol, ao vivo", Outra versão\nVelha Infância, Tribalistas', []);

  assert.deepEqual(songs.map(song => [song.title, song.artist]), [
    ['O Sol, Ao Vivo', 'Vitor Kley'],
    ['Velha Infância', 'Tribalistas'],
  ]);
});

test('rejects the whole file with invalid line numbers and preserves existing songs', () => {
  const current = [{ songId: 'existing', title: 'O Sol', artist: 'Vitor Kley' }];

  assert.throws(() => importGuestSongs('Velha Infância, Tribalistas\nlinha inválida', current), error => {
    assert.deepEqual(error.invalidLines, [2]);
    return true;
  });
  assert.equal(current.length, 1);
});

test('rejects more than 50 non-empty lines', () => {
  const source = Array.from({ length: 51 }, (_, index) => `Song ${index}, Artist`).join('\n');

  assert.throws(() => importGuestSongs(source, []), error => error.code === 'IMPORT_LIMIT_EXCEEDED');
});
