import type { RepertoireSnapshot, Song } from './api';

type Metric = { key: string; label: string; count: number; lastAppearance: string | null; periodicityDays: number | null; songCount?: number };
export type RepertoireMetrics = { frequentSongs: Metric[]; staleSongs: Metric[]; frequentArtists: Metric[]; staleArtists: Metric[] };

const normalizeArtist = (artist: string) => artist.trim().replace(/\s+/gu, ' ').toLocaleLowerCase('pt-BR');
const periodicity = (dates: number[]) => {
  if (dates.length < 2) return null;
  const intervals = dates.slice(1).map((date, index) => (date - dates[index]) / 86_400_000);
  return Math.round((intervals.reduce((sum, days) => sum + days, 0) / intervals.length) * 10) / 10;
};
const ordered = (items: Metric[]) => [...items].sort((a, b) => {
  if (a.lastAppearance === null && b.lastAppearance !== null) return -1;
  if (a.lastAppearance !== null && b.lastAppearance === null) return 1;
  if (a.lastAppearance !== b.lastAppearance) return (a.lastAppearance ?? '').localeCompare(b.lastAppearance ?? '');
  return a.label.localeCompare(b.label, 'pt-BR');
});

export function calculateRepertoireMetrics(songs: Song[], occurrences: RepertoireSnapshot[]): RepertoireMetrics {
  const songById = new Map(songs.map(song => [song.songId, song]));
  const songDates = new Map<string, number[]>();
  const artistDates = new Map<string, number[]>();
  const artistLabels = new Map<string, string>();
  const artistSongIds = new Map<string, Set<string>>();
  songs.forEach(song => {
    const key = normalizeArtist(song.artist);
    artistLabels.set(key, artistLabels.get(key) ?? song.artist);
    const ids = artistSongIds.get(key) ?? new Set<string>(); ids.add(song.songId); artistSongIds.set(key, ids);
  });
  occurrences.forEach(occurrence => {
    const timestamp = Date.parse(occurrence.createdAt);
    if (!Number.isFinite(timestamp)) return;
    const appearedSongs = new Set<string>();
    const appearedArtists = new Set<string>();
    occurrence.songs.forEach(entry => {
      const song = songById.get(entry.songId);
      if (!song || appearedSongs.has(song.songId)) return;
      appearedSongs.add(song.songId);
      const artistKey = normalizeArtist(song.artist);
      appearedArtists.add(artistKey);
      const dates = songDates.get(song.songId) ?? []; dates.push(timestamp); songDates.set(song.songId, dates);
    });
    appearedArtists.forEach(key => { const dates = artistDates.get(key) ?? []; dates.push(timestamp); artistDates.set(key, dates); });
  });
  const makeMetric = (key: string, label: string, dates: number[], songCount?: number): Metric => {
    const sorted = [...dates].sort((a, b) => a - b);
    return { key, label, count: sorted.length, lastAppearance: sorted.length ? new Date(sorted[sorted.length - 1]).toISOString() : null, periodicityDays: periodicity(sorted), ...(songCount === undefined ? {} : { songCount }) };
  };
  const songMetrics = songs.map(song => makeMetric(song.songId, song.title, songDates.get(song.songId) ?? []));
  const artistMetrics = [...artistSongIds].map(([key, ids]) => makeMetric(key, artistLabels.get(key) ?? key, artistDates.get(key) ?? [], ids.size));
  return {
    frequentSongs: songMetrics.filter(item => item.count >= 5), staleSongs: ordered(songMetrics),
    frequentArtists: artistMetrics.filter(item => item.count >= 5), staleArtists: ordered(artistMetrics),
  };
}
