export type AccountProfile = {
  accountId: string;
  email: string;
  artisticName: string;
  locality: string;
  phone: string;
};

export type Song = {
  songId: string;
  title: string;
  artist: string;
  author: string | null;
  genre: string | null;
  durationSeconds: number | null;
  musicBrainzRecordingId: string | null;
  stage: number | null;
};

export type Genre = { genreId: string; name: string };

export type SongInput = Omit<Song, 'songId' | 'musicBrainzRecordingId'>;

export type MusicBrainzRecording = {
  recordingId: string;
  title: string;
  artist: string;
  durationSeconds: number | null;
  score: number;
};

export type MusicBrainzMetadata = {
  title: string | null;
  author: string | null;
  genre: string | null;
  durationSeconds: number | null;
};

export type GuestSuggestion = { songs: { songId: string; stage: number; setNumber: number }[] };

export type SongPage = {
  content: Song[];
  number: number;
  size: number;
  totalPages: number;
  totalElements: number;
};

export type RepertoireDraft = {
  draftId: string;
  accountId: string;
  sets: SetConfiguration[];
  totalDurationMinutes: number;
  genre: string | null;
  notes: string | null;
  intention: string | null;
  songs: { songId: string; setNumber: number }[];
};

export type SetConfiguration = { setNumber: number; durationMinutes: number; targetSongCount: number };

export type RepertoireSnapshot = {
  snapshotId: string;
  title: string;
  createdAt: string;
  sets: SetConfiguration[];
  totalDurationMinutes: number;
  genre: string | null;
  notes: string | null;
  songs: { songId: string; title: string; artist: string; durationSeconds: number | null; stage: number | null; setNumber: number }[];
};
export type SavedRepertoire = RepertoireSnapshot & { repertoireId: string };

export type AiRepertoireDraft = Omit<RepertoireDraft, 'songs'> & {
  songs: { songId: string; stage: number; setNumber: number }[];
};

export class ApiFailure extends Error {
  readonly code: string;
  readonly details?: { invalidLines?: number[] };

  constructor(code: string, details?: { invalidLines?: number[] }) {
    super(code);
    this.code = code;
    this.details = details;
  }
}

const apiBase = '';
let csrfToken: string | undefined;

async function getCsrfToken() {
  if (csrfToken) return csrfToken;
  const response = await fetch(`${apiBase}/api/csrf-tokens/current`, { credentials: 'include' });
  if (!response.ok) throw new ApiFailure('INTERNAL_SERVER_ERROR');
  const value = await response.json() as { token: string };
  csrfToken = value.token;
  return csrfToken;
}

async function request<T>(path: string, options: RequestInit = {}, retryAfterRefresh = true): Promise<T> {
  const method = (options.method || 'GET').toUpperCase();
  const headers = new Headers(options.headers);
  if (method !== 'GET' && method !== 'HEAD' && method !== 'OPTIONS') {
    headers.set('X-XSRF-TOKEN', await getCsrfToken());
  }
  if (options.body && !(options.body instanceof FormData)) headers.set('Content-Type', 'application/json');
  const response = await fetch(`${apiBase}${path}`, { ...options, method, headers, credentials: 'include' });
  if (!response.ok) {
    if (response.status === 401 && retryAfterRefresh && path !== '/api/refresh-tokens' &&
        path !== '/api/account-sessions' && !path.startsWith('/api/password-resets')) {
      await request<void>('/api/refresh-tokens', { method: 'POST' }, false);
      return request<T>(path, options, false);
    }
    let error: { code?: string; details?: { invalidLines?: number[] } } = {};
    try { error = await response.json(); } catch { /* response has no error body */ }
    throw new ApiFailure(error.code || 'INTERNAL_SERVER_ERROR', error.details);
  }
  if (response.status === 204 || response.status === 200 && response.headers.get('content-length') === '0') return undefined as T;
  const text = await response.text();
  return text ? JSON.parse(text) as T : undefined as T;
}

const json = (value: unknown): RequestInit => ({ method: 'POST', body: JSON.stringify(value) });

export const api = {
  currentProfile: () => request<AccountProfile>('/api/account-profiles/current'),
  register: (input: Omit<AccountProfile, 'accountId'> & { password: string; recoveryPhrase: string }) =>
    request<AccountProfile>('/api/account-profiles', json(input)),
  login: (email: string, password: string) => request<void>('/api/account-sessions', json({ email, password })),
  resendConfirmation: (email: string) => request<void>('/api/email-confirmations', json({ email })),
  confirmEmail: (token: string) => request<AccountProfile>('/api/email-confirmations/current', json({ token })),
  resetPassword: (email: string, recoveryPhrase: string, newPassword: string) =>
    request<void>('/api/password-resets', json({ email, recoveryPhrase, newPassword })),
  logout: () => request<void>('/api/sessions/current', { method: 'DELETE' }),
  updateProfile: (input: Omit<AccountProfile, 'accountId'>) => request<AccountProfile>('/api/account-profiles/current', { method: 'PUT', body: JSON.stringify(input) }),
  songs: (page = 0, size = 50) => request<SongPage>(`/api/songs?page=${page}&size=${size}`),
  genres: () => request<Genre[]>('/api/genres', {}, false),
  repertoireDraft: () => request<RepertoireDraft>('/api/repertoires/current'),
  saveRepertoireDraft: (input: Omit<RepertoireDraft, 'draftId' | 'accountId' | 'totalDurationMinutes'>) =>
    request<RepertoireDraft>('/api/repertoires/current', { method: 'PUT', body: JSON.stringify(input) }),
  saveRepertoireSnapshot: (title: string) => request<SavedRepertoire>('/api/repertoires', { method: 'POST', body: JSON.stringify({ title }) }),
  repertoireSnapshots: () => request<RepertoireSnapshot[]>('/api/repertoire-occurrences'),
  savedRepertoires: () => request<SavedRepertoire[]>('/api/repertoires'),
  updateSavedRepertoire: (id: string, input: { title: string; songs: { songId: string; setNumber: number }[] }) =>
    request<SavedRepertoire>(`/api/repertoires/${id}`, { method: 'PUT', body: JSON.stringify(input) }),
  deleteSavedRepertoire: (id: string) => request<void>(`/api/repertoires/${id}`, { method: 'DELETE' }),
  aiRepertoireDraft: () => request<AiRepertoireDraft>('/api/ai-repertoire-drafts/current'),
  saveAiRepertoireDraft: (input: Omit<AiRepertoireDraft, 'draftId' | 'accountId' | 'totalDurationMinutes'>) =>
    request<AiRepertoireDraft>('/api/ai-repertoire-drafts/current', { method: 'PUT', body: JSON.stringify(input) }),
  generateAiRepertoire: () => request<AiRepertoireDraft>('/api/ai-repertoire-drafts', { method: 'POST' }),
  saveAiRepertoireSnapshot: (title: string) => request<SavedRepertoire>('/api/ai-repertoire-drafts/snapshots', { method: 'POST', body: JSON.stringify({ title }) }),
  addSong: (song: SongInput) => request<Song>('/api/songs', json(song)),
  updateSong: (id: string, song: SongInput) => request<Song>(`/api/songs/${id}`, { method: 'PUT', body: JSON.stringify(song) }),
  deleteSong: (id: string) => request<void>(`/api/songs/${id}`, { method: 'DELETE' }),
  autoLinkMusicBrainz: (id: string) =>
    request<Song | undefined>(`/api/songs/${id}/musicbrainz-matches/automatic-match`, { method: 'POST' }),
  searchPublicMusicBrainz: (title: string, artist: string) =>
    request<MusicBrainzRecording[]>(`/api/musicbrainz-recordings?title=${encodeURIComponent(title)}&artist=${encodeURIComponent(artist)}`, {}, false),
  lookupPublicMusicBrainz: (recordingId: string) =>
    request<MusicBrainzMetadata>(`/api/musicbrainz-recordings/${encodeURIComponent(recordingId)}`, {}, false),
  generateGuestSuggestion: (input: {
    sets: SetConfiguration[]; genre: string | null; notes: string | null;
    intention: string | null; songs: { songId: string; title: string; artist: string; durationSeconds: number | null }[];
  }) => request<GuestSuggestion>('/api/repertoire-suggestions', json(input), false),
  importSongs: (file: Blob, fileName: string) => {
    const form = new FormData();
    form.append('file', file, fileName);
    return request<void>('/api/song-imports', { method: 'POST', body: form });
  },
};

export function clearCsrfToken() { csrfToken = undefined; }
