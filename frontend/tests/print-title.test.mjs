import assert from 'node:assert/strict';
import test from 'node:test';
import { formatSongTitleForPrint } from '../src/export.ts';
import { ptBR } from '../src/i18n/pt-BR.ts';

test('printed song titles capitalize every word, including articles and prepositions', () => {
  for (const [original, expected] of [
    ['Alvorada voraz', 'Alvorada Voraz'],
    ['Smoke on the Water', 'Smoke On The Water'],
    ['PAIS E FILHOS', 'Pais E Filhos'],
    ['água de beber', 'Água De Beber'],
    ['i WANT to BREAK free', 'I Want To Break Free'],
  ]) assert.equal(formatSongTitleForPrint(original, ptBR.locale), expected);
});

test('printed titles preserve punctuation, accents, numbers and apostrophes inside words', () => {
  for (const [original, expected] of [
    ['"smoke on the water"', '"Smoke On The Water"'],
    ["DON'T STOP ME NOW", "Don't Stop Me Now"],
    ['pós-intervalo: coração!', 'Pós-Intervalo: Coração!'],
    ['nothing compares 2 u', 'Nothing Compares 2 U'],
    ['  alvorada   voraz  ', '  Alvorada   Voraz  '],
    ['', ''],
  ]) assert.equal(formatSongTitleForPrint(original, ptBR.locale), expected);
});
