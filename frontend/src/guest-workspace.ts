import { getStagesForSet } from './planner-rules.ts';
import type { MusicBrainzMetadata, MusicBrainzRecording } from './api.ts';

export type GuestSong = {
  songId: string;
  title: string;
  artist: string;
  author: string | null;
  genre: string | null;
  durationSeconds: number | null;
  musicBrainzRecordingId: string | null;
  musicBrainzNamesAllowed: boolean;
  stage: number | null;
};

export type GuestSongInput = Pick<GuestSong, 'title' | 'artist'> &
  Partial<Pick<GuestSong, 'author' | 'genre' | 'durationSeconds' | 'stage' | 'musicBrainzNamesAllowed'>>;

export class GuestImportError extends Error {
  readonly code: string;
  readonly invalidLines: number[];

  constructor(code: string, invalidLines: number[] = []) {
    super(code);
    this.code = code;
    this.invalidLines = invalidLines;
  }
}

export function addGuestSong(songs: GuestSong[], input: GuestSongInput): GuestSong[] {
  const title = input.title.trim();
  const artist = input.artist.trim();
  if (!title || !artist) throw new GuestImportError('SONG_FIELDS_REQUIRED');
  if (songs.some(song => normalizeTitle(song.title) === normalizeTitle(title))) return songs;
  return [...songs, {
    songId: crypto.randomUUID(),
    title,
    artist,
    author: input.author?.trim() || null,
    genre: input.genre?.trim() || null,
    durationSeconds: input.durationSeconds ?? null,
    musicBrainzRecordingId: null,
    musicBrainzNamesAllowed: input.musicBrainzNamesAllowed ?? false,
    stage: input.stage ?? null,
  }];
}

export function importGuestSongs(source: string, current: GuestSong[]): GuestSong[] {
  const rows = parseCsv(source);
  if (rows.length > 50) throw new GuestImportError('IMPORT_LIMIT_EXCEEDED');
  if (!rows.length) throw new GuestImportError('EMPTY_IMPORT_FILE');

  const invalidLines: number[] = [];
  const parsed: GuestSongInput[] = [];
  rows.forEach(({ fields: row, line }) => {
    if (row.length !== 2 || !row[0].trim() || !row[1].trim()) invalidLines.push(line);
    else parsed.push({ title: row[0], artist: row[1], musicBrainzNamesAllowed: true });
  });
  if (invalidLines.length) throw new GuestImportError('INVALID_IMPORT_FORMAT', invalidLines);

  return parsed.reduce<GuestSong[]>((songs, song) => addGuestSong(songs, song), [...current]);
}

function parseCsv(source: string): { fields: string[]; line: number }[] {
  source = source.replace(/^\uFEFF/, '');
  const rows: { fields: string[]; line: number }[] = [];
  let row: string[] = [];
  let field = '';
  let quoted = false;
  let closed = false;
  let line = 1;
  let startLine = 1;
  for (let index = 0; index < source.length; index += 1) {
    const character = source[index];
    if (quoted) {
      if (character === '"' && source[index + 1] === '"') { field += '"'; index += 1; }
      else if (character === '"') { quoted = false; closed = true; }
      else { field += character; if (character === '\n') line += 1; }
    } else if (character === '"' && field.length === 0) quoted = true;
    else if (character === ',') { row.push(field.trim()); field = ''; closed = false; }
    else if (character === '\n' || character === '\r') {
      if (character === '\r' && source[index + 1] === '\n') index += 1;
      row.push(field.trim());
      if (row.length > 1 || row.some(value => value.length > 0)) rows.push({ fields: row, line: startLine });
      row = []; field = ''; closed = false; line += 1; startLine = line;
    } else if (character === '"' || (closed && character.trim())) throw new GuestImportError('INVALID_IMPORT_FORMAT', [startLine]);
    else field += character;
  }
  if (quoted) throw new GuestImportError('INVALID_IMPORT_FORMAT', [startLine]);
  row.push(field.trim());
  if (row.length > 1 || row.some(value => value.length > 0)) rows.push({ fields: row, line: startLine });
  return rows;
}

export function editGuestSong(songs: GuestSong[], id: string, input: GuestSongInput): GuestSong[] {
  if (!input.title.trim() || !input.artist.trim()) throw new GuestImportError('SONG_FIELDS_REQUIRED');
  if (songs.some(song => song.songId !== id && normalizeTitle(song.title) === normalizeTitle(input.title))) throw new GuestImportError('DUPLICATE_SONG_TITLE');
  if (input.durationSeconds != null && (!Number.isSafeInteger(input.durationSeconds) || input.durationSeconds <= 0)) throw new GuestImportError('INVALID_DURATION');
  return songs.map(song => {
    if (song.songId !== id) return song;
    const namesChanged = input.title.trim() !== song.title || input.artist.trim() !== song.artist;
    return { ...song, ...input, title: input.title.trim(), artist: input.artist.trim(),
      musicBrainzNamesAllowed: namesChanged ? false : song.musicBrainzNamesAllowed,
      musicBrainzRecordingId: namesChanged ? null : song.musicBrainzRecordingId };
  });
}

export function compatibleGuestSets(stage: number | null, count: number): number[] {
  return stage === null ? [] : Array.from({ length: count }, (_, index) => index + 1)
    .filter(set => getStagesForSet(set, count as 1 | 2 | 3).includes(stage));
}

export function findGuestMatch(song: Pick<GuestSong, 'title' | 'artist'>, recordings: MusicBrainzRecording[]) {
  const normalize = (value: string) => value.normalize('NFD').replace(/\p{M}+/gu, '').toLowerCase().replace(/[^\p{L}\p{N}]+/gu, ' ').trim();
  return recordings.find(recording => normalize(recording.title) === normalize(song.title) && normalize(recording.artist) === normalize(song.artist));
}

export function applyGuestMetadata(song: GuestSong, searched: GuestSong, recording: MusicBrainzRecording, metadata: MusicBrainzMetadata): GuestSong {
  if (song.title !== searched.title || song.artist !== searched.artist) return song;
  return { ...song, title: song.musicBrainzNamesAllowed ? recording.title : song.title,
    artist: song.musicBrainzNamesAllowed ? recording.artist : song.artist,
    author: song.author || metadata.author, genre: song.genre || metadata.genre,
    durationSeconds: song.durationSeconds ?? metadata.durationSeconds ?? recording.durationSeconds ?? null,
    musicBrainzRecordingId: recording.recordingId, musicBrainzNamesAllowed: false };
}

function normalizeTitle(title: string): string {
  return title.trim().replace(/\s+/g, ' ').toLocaleLowerCase('pt-BR');
}
