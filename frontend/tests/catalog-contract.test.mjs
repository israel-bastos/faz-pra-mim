import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ptBR } from '../src/i18n/pt-BR.ts';

test('the library notice describes saved song classifications as persistent', () => {
  const notice = ptBR.screen.classificationPreviewNotice.toLocaleLowerCase('pt-BR');

  assert.match(notice, /salv|persist/);
  assert.doesNotMatch(notice, /serão perdidas|perdida ao recarregar/);
});
