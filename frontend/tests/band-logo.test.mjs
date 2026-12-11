import assert from 'node:assert/strict';
import test from 'node:test';
import { isSupportedBandLogo } from '../src/band-logo.ts';

test('logos accept standard raster formats up to 2 MiB and reject empty or unsupported files', () => {
  for (const type of ['image/png', 'image/jpeg', 'image/webp']) {
    assert.equal(isSupportedBandLogo({ type, size: 2 * 1024 * 1024 }), true);
  }
  for (const file of [{ type: 'image/svg+xml', size: 100 }, { type: 'text/plain', size: 100 },
    { type: 'image/png', size: 0 }, { type: 'image/png', size: 2 * 1024 * 1024 + 1 }]) {
    assert.equal(isSupportedBandLogo(file), false);
  }
});
