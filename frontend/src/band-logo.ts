export function isSupportedBandLogo(file: { type: string; size: number }): boolean {
  return ['image/png', 'image/jpeg', 'image/webp'].includes(file.type) && file.size > 0 && file.size <= 2 * 1024 * 1024;
}
