'use client';

import { ChangeEvent, FormEvent, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import { api, ApiFailure, Genre, SetConfiguration, Song } from '../api';
import type { SongInput } from '../api';
import { GuestImportError, GuestSong, addGuestSong, importGuestSongs, editGuestSong, compatibleGuestSets } from '../guest-workspace';
import { ptBR, message } from '../i18n/pt-BR';
import { createSetConfigurations, getStagesForSet, reorderItem, totalDurationMinutes } from '../planner-rules';
import { WorkspaceIcon as Icon } from './workspace-icon';
import { Feedback, FeedbackToast } from './feedback-toast';
import { guestSuggestionError, parseGuestDuration } from '../guest-feedback';
import { SongAssociationStatus } from './song-association-status';
import { BandLogoInput } from './band-logo-input';
import { formatSongTitleForPrint } from '../export';
import Link from 'next/link';
import Image from 'next/image';

type PlannedSong = { songId: string; setNumber: number; stage?: number };
type AssociationState = 'queued' | 'loading' | 'linked' | 'missing' | 'failed';
const copy = ptBR.guest;

function toLibrarySong(song: Song): GuestSong {
  return { ...song, musicBrainzNamesAllowed: false };
}

function toSongInput(song: GuestSong): SongInput {
  return { title: song.title, artist: song.artist, author: song.author, genre: song.genre,
    durationSeconds: song.durationSeconds, stage: song.stage };
}

async function listAccountSongs(): Promise<Song[]> {
  const firstPage = await api.songs(0, 100);
  const allSongs = [...firstPage.content];
  for (let page = 1; page < firstPage.totalPages; page += 1) allSongs.push(...(await api.songs(page, 100)).content);
  return allSongs;
}

function apiFailureText(failure: unknown): string {
  if (failure instanceof ApiFailure) return ptBR.domainErrors[failure.code as keyof typeof ptBR.domainErrors] || ptBR.account.connectionError;
  return ptBR.account.connectionError;
}

export default function AccountLibraryPage() {
  const router = useRouter();
  const [view, setView] = useState<'library' | 'planner'>('library');
  const [adding, setAdding] = useState(false);
  const [songs, setSongs] = useState<GuestSong[]>([]);
  const [plan, setPlan] = useState<PlannedSong[]>([]);
  const [manualPlan, setManualPlan] = useState<PlannedSong[]>([]);
  const [aiPlan, setAiPlan] = useState<PlannedSong[]>([]);
  const [mode, setMode] = useState<'manual' | 'ai'>('manual');
  const options = useRef({ manual: { sets: createSetConfigurations(2), title: '' }, ai: { sets: createSetConfigurations(2), title: '' } });
  const [genreFilter, setGenreFilter] = useState('');
  const [editing, setEditing] = useState<GuestSong | null>(null);
  const [editError, setEditError] = useState('');
  const editDialog = useRef<HTMLDialogElement>(null);
  const [associations, setAssociations] = useState<Record<string, AssociationState>>({});
  const [genres, setGenres] = useState<Genre[]>([]);
  const [genreLoading, setGenreLoading] = useState(true);
  const [genreFailed, setGenreFailed] = useState(false);
  const [genreRequest, setGenreRequest] = useState(0);
  const [feedback, setFeedback] = useState<Feedback | null>(null);
  const queue = useRef<GuestSong[]>([]);
  const running = useRef(false);
  const [metadataBusy, setMetadataBusy] = useState(false);
  const [remaining, setRemaining] = useState(0);
  const [title, setTitle] = useState('');
  const [artist, setArtist] = useState('');
  const [songGenre, setSongGenre] = useState('');
  const [bandLogo, setBandLogo] = useState('');
  const [search, setSearch] = useState('');
  const [sets, setSets] = useState<SetConfiguration[]>(createSetConfigurations(2));
  const setCount = sets.length;
  const duration = totalDurationMinutes(sets);
  const [genre, setGenre] = useState('');
  const [intention, setIntention] = useState('');
  const [repertoireTitle, setRepertoireTitle] = useState('');
  const [aiGenerating, setAiGenerating] = useState(false);
  const [error, setErrorValue] = useState('');
  const [notice, setNoticeValue] = useState('');
  const [libraryLoaded, setLibraryLoaded] = useState(false);
  const [draftsLoaded, setDraftsLoaded] = useState(false);
  const [artisticName, setArtisticName] = useState('');

  const setError = useCallback((value: string) => {
    setErrorValue(value);
    if (value) setFeedback({ kind: 'error', message: value });
    else setFeedback(current => current?.kind === 'error' ? null : current);
  }, []);

  const setNotice = useCallback((value: string, warning = false) => {
    setNoticeValue(value);
    if (value) setFeedback({ kind: warning ? 'warning' : 'success', message: value });
    else setFeedback(current => current?.kind !== 'error' ? null : current);
  }, []);

  const enrichSongs = useCallback(async (added: GuestSong[] = []) => {
    for (const song of added) {
      const index = queue.current.findIndex(item => item.songId === song.songId);
      if (index === -1) queue.current.push(song); else queue.current[index] = song;
    }
    if (added.length) setAssociations(current => ({ ...current, ...Object.fromEntries(added.map(song => [song.songId, 'queued' as const])) }));
    if (running.current) return;
    running.current = true; setMetadataBusy(true); setError('');
    const missing: GuestSong[] = [];
    let failed = false;
    try {
      while (queue.current.length) {
        setRemaining(queue.current.length);
        const song = queue.current[0];
        setAssociations(current => ({ ...current, [song.songId]: 'loading' }));
        const linkedSong = await api.autoLinkMusicBrainz(song.songId);
        if (linkedSong) {
          const linked = toLibrarySong(linkedSong);
          setSongs(current => current.map(item => item.songId === linked.songId ? linked : item));
          setAssociations(current => ({ ...current, [song.songId]: 'linked' }));
        } else {
          missing.push(song);
          setAssociations(current => ({ ...current, [song.songId]: 'missing' }));
        }
        queue.current.shift();
      }
    } catch {
      failed = true;
      const failedSong = queue.current[0];
      if (failedSong) setAssociations(current => ({ ...current, [failedSong.songId]: 'failed' }));
      setError(copy.metadataFailure);
    }
    finally {
      setRemaining(queue.current.length); running.current = false; setMetadataBusy(false);
      if (missing.length && !failed) setNotice(message(copy.associationMissingAlert, { count: missing.length }), true);
    }
  }, [setError, setNotice]);

  useEffect(() => {
    let active = true;
    api.genres().then(value => {
      if (active) { setGenres(value); setGenreFailed(false); setGenreLoading(false); }
    }, () => {
      if (active) {
        setGenreFailed(true); setGenreLoading(false); setErrorValue(copy.genreFailure);
        setFeedback({ kind: 'error', message: copy.genreFailure });
      }
    });
    return () => { active = false; };
  }, [genreRequest]);

  useEffect(() => {
    let active = true;
    api.currentProfile().then(async profile => {
      if (!active) return;
      setArtisticName(profile.artisticName);
      const storedSongs = (await listAccountSongs()).map(toLibrarySong);
      if (!active) return;
      setSongs(storedSongs);
      const [manualDraft, aiDraft] = await Promise.all([api.repertoireDraft(), api.aiRepertoireDraft()]);
      if (!active) return;
      const manualSets = manualDraft.sets?.length ? manualDraft.sets : createSetConfigurations(2);
      const aiSets = aiDraft.sets?.length ? aiDraft.sets : createSetConfigurations(2);
      options.current.manual = { sets: manualSets, title: '' };
      options.current.ai = { sets: aiSets, title: '' };
      const storedManual = manualDraft.songs.map(item => ({ songId: item.songId, setNumber: item.setNumber }));
      const storedAi = aiDraft.songs.map(item => ({ songId: item.songId, setNumber: item.setNumber, stage: item.stage }));
      setManualPlan(storedManual); setAiPlan(storedAi);
      setSets(manualSets); setPlan(storedManual); setDraftsLoaded(true);
      setLibraryLoaded(true);
      const songsWithoutMetadata = storedSongs.filter(song => !song.musicBrainzRecordingId);
      if (songsWithoutMetadata.length) void enrichSongs(songsWithoutMetadata);
    }).catch(failure => {
      if (!active) return;
      if (failure instanceof ApiFailure && failure.code === 'INVALID_CREDENTIALS') router.replace('/login');
      else { setError(apiFailureText(failure)); setLibraryLoaded(true); }
    });
    return () => { active = false; };
  }, [enrichSongs, router, setError]);

  useEffect(() => {
    if (!draftsLoaded) return;
    const timeout = window.setTimeout(() => {
      const save = mode === 'manual'
        ? api.saveRepertoireDraft({ sets, genre: genre.trim() || null, notes: null, intention: intention.trim() || null,
          songs: plan.map(item => ({ songId: item.songId, setNumber: item.setNumber })) })
        : api.saveAiRepertoireDraft({ sets, genre: genre.trim() || null, notes: null, intention: intention.trim() || null,
          songs: plan.filter(item => item.stage !== undefined).map(item => ({ songId: item.songId, stage: item.stage!, setNumber: item.setNumber })) });
      void save.catch(failure => setError(apiFailureText(failure)));
      options.current[mode] = { sets, title: repertoireTitle };
      if (mode === 'manual') setManualPlan(plan); else setAiPlan(plan);
    }, 350);
    return () => window.clearTimeout(timeout);
  }, [draftsLoaded, mode, sets, plan, genre, intention, repertoireTitle, setError]);

  const planById = useMemo(() => new Map(plan.map(item => [item.songId, item])), [plan]);
  const filteredSongs = useMemo(() => {
    const query = search.trim().toLocaleLowerCase('pt-BR');
    return songs.filter(song => (!genreFilter || song.genre === genreFilter) && (!query || `${song.title} ${song.artist}`.toLocaleLowerCase('pt-BR').includes(query)));
  }, [songs, search, genreFilter]);
  const plannedSongs = useMemo(() => plan.flatMap(item => {
    const song = songs.find(candidate => candidate.songId === item.songId);
    return song ? [{ ...item, song }] : [];
  }), [plan, songs]);

  async function submitSong(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(''); setNotice('');
    if (!title.trim() || !artist.trim()) { setError(copy.songRequired); return; }
    if (songs.some(song => song.title.trim().replace(/\s+/g, ' ').toLocaleLowerCase('pt-BR') === title.trim().replace(/\s+/g, ' ').toLocaleLowerCase('pt-BR'))) {
      setError(copy.duplicate); return;
    }
    try {
      const draft = addGuestSong(songs, { title, artist, genre: songGenre });
      const savedSong = toLibrarySong(await api.addSong(toSongInput(draft[draft.length - 1])));
      setSongs(current => [...current, savedSong]);
      setTitle(''); setArtist(''); setSongGenre(''); setNotice(ptBR.account.songAddedNotice);
      setAdding(false);
      void enrichSongs([savedSong]);
    } catch (failure) { setError(apiFailureText(failure)); }
  }

  async function importFile(event: ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0];
    event.currentTarget.value = '';
    if (!file) return;
    setError(''); setNotice('');
    try {
      importGuestSongs(await file.text(), songs);
      const knownIds = new Set(songs.map(song => song.songId));
      await api.importSongs(file, file.name);
      const imported = (await listAccountSongs()).map(toLibrarySong);
      setSongs(imported); setNotice(ptBR.account.libraryImportSaved);
      const newSongs = imported.filter(song => !knownIds.has(song.songId) && !song.musicBrainzRecordingId);
      if (newSongs.length) void enrichSongs(newSongs);
    } catch (failure) {
      if (failure instanceof GuestImportError && failure.code === 'INVALID_IMPORT_FORMAT') {
        setError(copy.importInvalid.replace('{lines}', failure.invalidLines.join(', ')));
      } else if (failure instanceof GuestImportError && failure.code === 'IMPORT_LIMIT_EXCEEDED') setError(copy.importLimit);
      else if (failure instanceof GuestImportError) setError(copy.importFailure);
      else if (failure instanceof ApiFailure && failure.code === 'INVALID_IMPORT_FORMAT' && failure.details?.invalidLines?.length) {
        setError(copy.importInvalid.replace('{lines}', failure.details.invalidLines.join(', ')));
      } else setError(apiFailureText(failure));
    }
  }

  function togglePlan(song: GuestSong) {
    if (!planById.has(song.songId) && song.durationSeconds === null) setFeedback({ kind: 'warning', message: copy.unknownDurationWarning });
    const possibleSets = compatibleGuestSets(song.stage, setCount as 1 | 2 | 3);
    setPlan(current => current.some(item => item.songId === song.songId)
      ? current.filter(item => item.songId !== song.songId)
      : !possibleSets.length || song.stage === null ? current : [...current, { songId: song.songId, setNumber: possibleSets[0], stage: song.stage }]);
  }

  function moveSong(index: number, direction: -1 | 1) {
    setPlan(current => reorderItem(current, index, direction));
  }

  function updateSetCount(count: number) {
    if (mode === 'manual' && plan.some(item => !compatibleGuestSets(item.stage ?? null, count).length)) {
      setError(copy.classifyFirst); return;
    }
    setSets(current => createSetConfigurations(count, current));
    setPlan(current => current.map(item => {
      if (mode === 'manual') {
        const sets = compatibleGuestSets(item.stage ?? null, count);
        return { ...item, setNumber: sets.includes(item.setNumber) ? item.setNumber : sets[0] };
      }
      const setNumber = Math.min(item.setNumber, count);
      if (item.stage === undefined) return { ...item, setNumber };
      const allowedStages = getStagesForSet(setNumber, count as 1 | 2 | 3);
      const stage = allowedStages.includes(item.stage) ? item.stage : allowedStages.reduce((closest, candidate) =>
        Math.abs(candidate - item.stage!) < Math.abs(closest - item.stage!) ? candidate : closest);
      return { ...item, setNumber, stage };
    }));
  }

  async function generateSuggestion() {
    if (!songs.length) { setError(copy.aiNoSongs); return; }
    if (sets.some(set => !Number.isInteger(set.durationMinutes) || set.durationMinutes < 1 || set.durationMinutes > 120
      || !Number.isInteger(set.targetSongCount) || set.targetSongCount < 1)) {
      setError(copy.invalidSetConfiguration); return;
    }
    const libraryMinutes = songs.reduce((total, song) => total + (song.durationSeconds ?? 0), 0) / 60;
    if (libraryMinutes <= duration) {
      setError(guestSuggestionError(new ApiFailure('LIBRARY_DURATION_INSUFFICIENT'), duration, libraryMinutes)); return;
    }
    setAiGenerating(true); setError(''); setNotice('');
    try {
      await api.saveAiRepertoireDraft({
        sets, genre: genre.trim() || null, notes: null, intention: intention.trim() || null,
        songs: plan.filter(item => item.stage !== undefined).map(item => ({ songId: item.songId, stage: item.stage!, setNumber: item.setNumber })),
      });
      const result = await api.generateAiRepertoire();
      setPlan(result.songs.map(item => ({ songId: item.songId, setNumber: item.setNumber, stage: item.stage })));
      setNotice(copy.suggestionResult);
    } catch (failure) { setError(guestSuggestionError(failure, duration, libraryMinutes)); }
    finally { setAiGenerating(false); }
  }

  function switchMode(next: 'manual' | 'ai') {
    if (next === mode) return;
    options.current[mode] = { sets, title: repertoireTitle };
    if (mode === 'manual') setManualPlan(plan); else setAiPlan(plan);
    setPlan(next === 'manual' ? manualPlan : aiPlan); setMode(next);
    setSets(options.current[next].sets); setRepertoireTitle(options.current[next].title);
  }

  function retryAssociation(song: GuestSong) {
    if (running.current || !['failed', 'queued'].includes(associations[song.songId])) return;
    queue.current = [song, ...queue.current.filter(item => item.songId !== song.songId)];
    void enrichSongs();
  }

  async function saveEdit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); if (!editing) return;
    try {
      const data = new FormData(event.currentTarget);
      const durationSeconds = parseGuestDuration(String(data.get('minutes')), String(data.get('seconds')));
      const next = editGuestSong(songs, editing.songId, { title: String(data.get('title')), artist: String(data.get('artist')), genre: data.has('genre') ? String(data.get('genre')).trim() || null : editing.genre, durationSeconds });
      const changed = next.find(song => song.songId === editing.songId)!;
      const saved = toLibrarySong(await api.updateSong(editing.songId, toSongInput(changed)));
      setSongs(current => current.map(song => song.songId === saved.songId ? saved : song)); editDialog.current?.close();
      if (changed.title !== editing.title || changed.artist !== editing.artist) {
        void enrichSongs([saved]);
      }
    } catch (failure) {
      const text = failure instanceof GuestImportError ? failure.code === 'DUPLICATE_SONG_TITLE' ? copy.duplicate : ptBR.account.invalidDuration : apiFailureText(failure);
      setEditError(text); setError(text);
    }
  }

  async function classify(song: GuestSong, stage: number | null) {
    try {
      const saved = toLibrarySong(await api.updateSong(song.songId, toSongInput({ ...song, stage })));
      setSongs(current => current.map(item => item.songId === saved.songId ? saved : item));
    } catch (failure) { setError(apiFailureText(failure)); return; }
    const update = (current: PlannedSong[]) => current.flatMap(item => {
      if (item.songId !== song.songId) return [item];
      const compatible = compatibleGuestSets(stage, mode === 'manual' ? setCount as 1 | 2 | 3 : options.current.manual.sets.length as 1 | 2 | 3);
      return stage === null || !compatible.length ? [] : [{ ...item, stage, setNumber: compatible.includes(item.setNumber) ? item.setNumber : compatible[0] }];
    });
    if (mode === 'manual') setPlan(update); else setManualPlan(update);
  }

  async function removeSong(song: GuestSong) {
    if (!window.confirm(copy.confirmRemove)) return;
    try {
      await api.deleteSong(song.songId);
      queue.current = queue.current.filter(item => item.songId !== song.songId);
      setRemaining(queue.current.length);
      const keep = (items: PlannedSong[]) => items.filter(item => item.songId !== song.songId);
      setSongs(current => current.filter(item => item.songId !== song.songId));
      setPlan(keep); setManualPlan(keep); setAiPlan(keep);
    } catch (failure) { setError(apiFailureText(failure)); }
  }

  async function logout() {
    try { await api.logout(); router.replace('/login'); }
    catch (failure) { setError(apiFailureText(failure)); }
  }

  const knownMinutes = plannedSongs.reduce((total, item) => total + (item.song.durationSeconds ?? 0), 0) / 60;
  const songCountLabel = songs.length === 1 ? copy.oneSong : message(copy.songCount, { count: songs.length });
  const songGenres = Array.from(new Set([...genres.map(item => item.name), ...songs.map(song => song.genre).filter((value): value is string => Boolean(value))])).sort((a, b) => a.localeCompare(b, ptBR.locale));

  if (!libraryLoaded) return <main className="min-h-dvh bg-canvas text-ink"><div className="mx-auto grid min-h-dvh max-w-6xl place-items-center px-5"><p className="text-sm text-muted" role="status">{ptBR.account.loading}</p></div></main>;

  return <main className="min-h-dvh text-ink">
    {feedback ? <FeedbackToast feedback={feedback} onClose={() => setFeedback(null)} /> : null}<div className="screen-only">
      <header className="border-b border-line bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-5 py-5 sm:px-8 lg:py-4">
          <div className="flex items-center gap-2.5 text-lg font-semibold tracking-tight"><Icon name="music" /><span>{ptBR.account.brand}</span></div>
          <nav aria-label={ptBR.account.accountNavigation} className="flex items-center gap-1 text-sm sm:gap-2">
            <span className="hidden max-w-40 truncate text-xs text-muted sm:block">{artisticName}</span>
            <Link href="/profile" className="rounded-full px-3 py-2 font-medium text-muted hover:bg-canvas hover:text-ink">{ptBR.account.profile}</Link>
            <button type="button" onClick={() => void logout()} className="rounded-full px-3 py-2 font-medium text-muted hover:bg-canvas hover:text-ink">{ptBR.account.logout}</button>
          </nav>
          <nav aria-label={copy.navigation} className="fixed inset-x-0 bottom-0 z-30 grid grid-cols-2 border-t border-line bg-white px-3 pt-2 pb-[max(.5rem,env(safe-area-inset-bottom))] lg:static lg:flex lg:gap-1 lg:rounded-full lg:border lg:bg-canvas lg:p-1">
            {([{ value: 'library', label: copy.musicTab, icon: 'library' }, { value: 'planner', label: copy.repertoireTab, icon: 'list' }] as const).map(item => <button key={item.value} type="button" aria-current={view === item.value ? 'page' : undefined} onClick={() => setView(item.value)} className={`flex min-h-14 min-w-0 flex-col items-center justify-center gap-1 rounded-2xl px-3 py-2 text-xs font-medium transition-colors lg:min-h-11 lg:flex-row lg:gap-2 lg:rounded-full lg:px-6 lg:text-sm ${view === item.value ? 'bg-ink text-white lg:bg-white lg:text-ink lg:shadow-sm' : 'text-muted hover:bg-canvas'}`}><Icon name={item.icon} /><span>{item.label}</span></button>)}
          </nav>
          <span className="text-xs text-muted lg:hidden">{songCountLabel}</span>
          <span className="hidden text-xs text-muted lg:block">{ptBR.account.librarySavedBadge}</span>
        </div>
      </header>
      <div className="mx-auto max-w-6xl px-5 pt-8 pb-32 sm:px-8 sm:pt-12 lg:pb-16">
        <header className="mb-7 sm:mb-9">
          <h1 className="text-[2rem] leading-[1.1] font-semibold tracking-[-.04em] sm:text-5xl">{view === 'library' ? copy.libraryTitle : copy.plannerTitle}</h1>
          <p className="mt-4 max-w-xl text-base leading-relaxed text-muted">{view === 'library' ? copy.libraryIntro : copy.plannerIntro}</p>
        </header>
        <div className="mb-5 grid gap-3 empty:hidden">{genreFailed ? <button type="button" className="btn justify-self-start" onClick={() => { setError(''); setGenreLoading(true); setGenreFailed(false); setGenreRequest(current => current + 1); }}>{copy.genreRetry}</button> : null}
          {error ? <p className="guest-error">{error}</p> : null}
          {notice && view === 'library' ? <p className="rounded-2xl border border-line bg-white px-4 py-3 text-sm text-muted" role="status">{notice}</p> : null}
          {metadataBusy ? <p className="text-sm text-muted" role="status">{message(copy.metadataProgress, { remaining })}</p> : remaining ? <button type="button" className="btn justify-self-start" onClick={() => void enrichSongs()}>{copy.retryMetadata}</button> : null}
        </div>

        {view === 'library' ? <section aria-label={copy.libraryHeading}>
          <div className="mb-5 flex flex-wrap items-center justify-between gap-3"><h2 className="text-lg font-semibold">{songCountLabel}</h2><button type="button" className="btn-primary" aria-expanded={adding} aria-controls="add-song-form" onClick={() => setAdding(!adding)}><Icon name={adding ? 'close' : 'plus'} />{adding ? copy.close : copy.newSong}</button></div>
          {adding ? <form id="add-song-form" className="panel mb-5 grid gap-4 sm:grid-cols-2" onSubmit={submitSong}>
            <label className="field-label">{copy.songTitle}<input autoFocus className="field" value={title} onChange={event => setTitle(event.target.value)} required /></label>
            <label className="field-label">{copy.artist}<input className="field" value={artist} onChange={event => setArtist(event.target.value)} required /></label>
            <label className="field-label sm:col-span-2">{copy.songGenre}<select aria-label={copy.songGenre} className="field" value={songGenre} disabled={genreLoading || genreFailed} onChange={event => setSongGenre(event.target.value)}><option value="">{genreLoading ? copy.genreLoading : copy.unclassified}</option>{genres.map(item => <option value={item.name} key={item.genreId}>{item.name}</option>)}</select></label>
            <button className="btn-primary sm:col-span-2 sm:justify-self-end" type="submit" disabled={metadataBusy || aiGenerating}>{copy.includeSong}</button>
          </form> : null}
          <details className="mb-5 rounded-2xl border border-dashed border-neutral-300 bg-white px-5 open:pb-5">
            <summary className="flex min-h-14 items-center gap-3 py-3 text-sm font-medium"><Icon name="upload" />{copy.importShort}<span className="ml-auto text-xs font-normal text-muted">{copy.importFormats}</span></summary>
            <label className="field-label mt-3">{ptBR.account.importTxt}<input className="min-h-12 w-full min-w-0 rounded-xl border border-line p-3 text-sm file:mr-3 file:rounded-lg file:border-0 file:bg-canvas file:px-3 file:py-2" type="file" disabled={metadataBusy || aiGenerating} accept=".txt,text/plain" onChange={importFile} aria-describedby="import-help" /></label>
            <p id="import-help" className="mt-3 text-sm leading-relaxed text-muted">{copy.importHelp}</p>
          </details>
          {!songs.length ? <div className="panel flex min-h-72 flex-col items-center justify-center px-7 text-center sm:min-h-80"><Icon name="music" width="32" height="32" className="mb-6 text-muted" /><h2 className="max-w-sm text-2xl leading-snug font-semibold tracking-tight">{copy.emptyLibraryTitle}</h2><p className="mt-3 max-w-sm text-sm leading-relaxed text-muted">{copy.emptyLibraryHelp}</p></div> : <div className="panel">
            <ul>{songs.map((song, index) => <li key={song.songId} className="song-row">
              <div className="flex items-start gap-3 sm:gap-4"><span className="hidden size-12 shrink-0 items-center justify-center rounded-xl bg-canvas sm:flex text-xs font-medium text-muted tabular-nums">{String(index + 1).padStart(2, '0')}</span><div className="min-w-0 flex-1"><h3 className="truncate text-base font-semibold">{song.title}</h3><p className="mt-1 truncate text-sm text-muted">{song.artist}</p><p className="mt-1.5 text-xs text-muted">{song.genre || ptBR.account.metadataNotAvailable} · {song.durationSeconds ? message(copy.minutes, { value: (song.durationSeconds / 60).toLocaleString(ptBR.locale, { maximumFractionDigits: 1 }) }) : copy.unknownDuration}</p></div><div className="flex shrink-0 gap-1"><SongAssociationStatus state={associations[song.songId] === 'linked' && song.durationSeconds === null ? 'incomplete' : associations[song.songId]} title={song.title} busy={metadataBusy} onRetry={() => retryAssociation(song)} /><button className="btn !px-3" type="button" aria-label={ptBR.account.editSong} disabled={metadataBusy || aiGenerating} onClick={() => { setEditing(song); setEditError(''); editDialog.current?.showModal(); }}><Icon name="edit" /></button><button className="btn !px-3" type="button" aria-label={ptBR.account.deleteSong} disabled={metadataBusy || aiGenerating} onClick={() => removeSong(song)}><Icon name="trash" /></button></div></div>
              {associations[song.songId] === 'missing' || associations[song.songId] === 'linked' && song.durationSeconds === null ? <p className="text-xs leading-relaxed text-muted sm:ml-16">{associations[song.songId] === 'missing' ? copy.associationManualHelp : copy.associationDurationHelp}</p> : null}
              <label className="field-label sm:ml-16 sm:max-w-xs"><span className="text-xs text-muted">{copy.stage}</span><select className="field" value={song.stage ?? ''} onChange={event => classify(song, event.target.value === '' ? null : Number(event.target.value))}><option value="">{copy.unclassified}</option>{ptBR.screen.stageOrder.map((label, index) => <option value={index} key={label}>{label}</option>)}</select></label>
            </li>)}</ul>
          </div>}
        </section> : <section aria-label={copy.plannerHeading}>
          <div className="mb-6 flex max-w-md rounded-full border border-line bg-neutral-200/50 p-1">{(['manual', 'ai'] as const).map(value => <button key={value} type="button" disabled={aiGenerating} aria-pressed={mode === value} onClick={() => switchMode(value)} className={`min-h-12 flex-1 rounded-full px-4 py-3 text-sm font-medium ${mode === value ? 'bg-white text-ink shadow-sm' : 'text-muted'}`}>{value === 'manual' ? copy.manualTab : copy.aiTab}</button>)}</div>
          <div className="grid items-start gap-5 lg:grid-cols-2">
            <section className="panel"><h2 className="mb-5 text-lg font-semibold">{copy.showSettings}</h2><div className="grid grid-cols-2 gap-4">
              <label className="field-label">{copy.setCount}<select className="field" disabled={aiGenerating} value={setCount} onChange={event => updateSetCount(Number(event.target.value))}>{[1, 2, 3].map(value => <option value={value} key={value}>{value}</option>)}</select></label>
            </div>
            <div className="mt-4 grid gap-3">{sets.map((set, index) => <fieldset className="grid grid-cols-2 gap-3 rounded-xl border border-line p-3" key={set.setNumber}><legend className="px-1 text-sm font-medium">{message(copy.setLabel, { number: set.setNumber })}</legend><label className="field-label">{copy.setDuration}<input className="field" type="number" min="1" max="120" step="1" value={set.durationMinutes} disabled={aiGenerating} onChange={event => setSets(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, durationMinutes: Number(event.target.value) } : item))} /></label><label className="field-label">{copy.targetSongCount}<input className="field" type="number" min="1" step="1" value={set.targetSongCount} disabled={aiGenerating} onChange={event => setSets(current => current.map((item, itemIndex) => itemIndex === index ? { ...item, targetSongCount: Number(event.target.value) } : item))} /></label></fieldset>)}<p className="text-sm font-medium">{copy.totalShowDuration}: {duration} min</p></div>
            {mode === 'ai' ? <div className="mt-6 grid gap-5"><h2 className="text-xl font-semibold tracking-tight">{copy.aiHeading}</h2><p className="text-sm leading-relaxed text-muted">{copy.aiHelp}</p><label className="field-label">{copy.genre}<select className="field" value={genre} disabled={genreLoading || genreFailed} onChange={event => setGenre(event.target.value)}><option value="">{genreLoading ? copy.genreLoading : copy.anyGenre}</option>{genres.map(item => <option value={item.name} key={item.genreId}>{item.name}</option>)}</select></label><label className="field-label">{copy.intention}<textarea className="field min-h-28 resize-y" value={intention} onChange={event => setIntention(event.target.value)} placeholder={copy.intentionPlaceholder} /></label><p className="text-xs leading-relaxed text-muted">{copy.privacyNotice}</p><button className="btn-primary" type="button" disabled={aiGenerating} onClick={() => void generateSuggestion()}>{aiGenerating ? copy.generating : copy.generate}</button></div> : <>
              <h2 className="mt-7 mb-4 text-lg font-semibold">{copy.availableSongs}</h2>
              <div className="grid gap-3 sm:grid-cols-2"><label className="field-label">{copy.searchSongs}<input className="field" value={search} onChange={event => setSearch(event.target.value)} placeholder={copy.songSearchPlaceholder} /></label><label className="field-label">{copy.songGenre}<select aria-label={copy.songGenre} className="field" value={genreFilter} disabled={genreLoading || genreFailed} onChange={event => setGenreFilter(event.target.value)}><option value="">{copy.allGenres}</option>{songGenres.map(value => <option key={value}>{value}</option>)}</select></label></div>
              <p className="mt-4 text-xs leading-relaxed text-muted">{copy.classifyFirst}</p>
              {!filteredSongs.length ? <p className="py-10 text-center text-sm text-muted">{songs.length ? ptBR.account.noSongsMatched : copy.emptyLibrary}</p> : <ul className="mt-2">{filteredSongs.map(song => <li key={song.songId} className="song-row !flex-row items-center justify-between"><div className="min-w-0"><h3 className="truncate text-sm font-semibold">{song.title}</h3><p className="mt-1 truncate text-sm text-muted">{song.artist}</p><p className="mt-1 text-xs text-muted">{song.stage === null ? copy.unclassified : ptBR.screen.stageOrder[song.stage]}</p></div><button className={planById.has(song.songId) ? 'btn shrink-0' : 'btn-primary shrink-0'} type="button" disabled={!planById.has(song.songId) && !compatibleGuestSets(song.stage, setCount).length} onClick={() => togglePlan(song)}>{planById.has(song.songId) ? copy.removeFromPlan : copy.addToPlan}</button></li>)}</ul>}
            </>}
            <a className="mt-5 flex min-h-12 items-center justify-between border-t border-line pt-4 text-sm font-medium text-accent lg:hidden" href="#show-sheet">{copy.openSetlist}<Icon name="arrow" /></a>
            </section>
            <section id="show-sheet" className="panel scroll-mt-5"><div className="mb-5 flex flex-wrap items-center justify-between gap-3"><h2 className="text-lg font-semibold">{copy.printHeading}</h2><span className="rounded-full bg-canvas px-3 py-2 text-xs text-muted">{message(copy.selectedSongs, { count: plan.length })}</span></div>
              <label className="field-label">{copy.titleForPrint}<input className="field" maxLength={100} value={repertoireTitle} onChange={event => setRepertoireTitle(event.target.value)} placeholder={copy.titlePlaceholder} /></label><p className="mt-4 text-sm text-muted">{message(copy.knownDuration, { minutes: knownMinutes.toLocaleString(ptBR.locale, { maximumFractionDigits: 1 }) })} · {message(copy.durationLabel, { minutes: duration, sets: setCount })}</p>
              {plannedSongs.some(item => item.song.durationSeconds === null) ? <p role="status" className="mt-4 rounded-xl bg-amber-50 p-3 text-sm leading-relaxed text-amber-900">{copy.unknownDurationWarning}</p> : null}
              {!plannedSongs.length ? <p className="py-14 text-center text-sm leading-relaxed text-muted">{copy.emptyPlan}</p> : <ol className="mt-5">{plannedSongs.map((item, index) => <li key={item.songId} className="song-row">
                <div className="flex items-center gap-3"><span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-canvas text-sm text-muted tabular-nums">{index + 1}</span><div className="min-w-0 flex-1"><h3 className="truncate font-semibold">{item.song.title}</h3><p className="mt-1 truncate text-sm text-muted">{item.song.artist}</p></div><button type="button" className="btn !px-3" aria-label={copy.removeFromPlan} onClick={() => setPlan(current => current.filter(candidate => candidate.songId !== item.songId))}><Icon name="close" /></button></div>
                <div className="grid grid-cols-2 gap-3"><label className="field-label">{copy.setField}<select className="field" value={item.setNumber} onChange={event => { const setNumber = Number(event.target.value); setPlan(current => current.map(candidate => candidate.songId === item.songId ? { ...candidate, setNumber } : candidate)); }}>{compatibleGuestSets(item.stage ?? null, setCount).map(value => <option value={value} key={value}>{message(copy.setLabel, { number: value })}</option>)}</select></label>{mode === 'ai' ? <label className="field-label">{copy.stage}<select className="field" value={item.stage} onChange={event => { const stage = Number(event.target.value); setPlan(current => current.map(candidate => candidate.songId === item.songId ? { ...candidate, stage } : candidate)); }}>{getStagesForSet(item.setNumber, setCount as 1 | 2 | 3).map(value => <option value={value} key={value}>{ptBR.screen.stageOrder[value]}</option>)}</select></label> : <div className="grid content-end pb-3 text-sm text-muted">{item.stage !== undefined ? ptBR.screen.stageOrder[item.stage] : copy.unclassified}</div>}</div>
                <div className="flex gap-2"><button type="button" className="btn flex-1" aria-label={copy.moveEarlier} disabled={index === 0} onClick={() => moveSong(index, -1)}><Icon name="up" /><span>{copy.moveEarlier}</span></button><button type="button" className="btn flex-1" aria-label={copy.moveLater} disabled={index === plannedSongs.length - 1} onClick={() => moveSong(index, 1)}><Icon name="down" /><span>{copy.moveLater}</span></button></div>
              </li>)}</ol>}
              <BandLogoInput value={bandLogo} onChange={setBandLogo} />
              <button className="btn-primary mt-5 w-full" type="button" disabled={!plannedSongs.length} onClick={() => { document.title = repertoireTitle.trim() || copy.defaultRepertoireTitle; window.print(); }}><Icon name="print" />{copy.print}</button><p className="mt-3 text-xs leading-relaxed text-muted">{copy.printTip}</p>
            </section>
          </div>
        </section>}
        <p className="mt-8 text-center text-xs leading-relaxed text-muted">{ptBR.account.librarySavedNotice}</p>
      </div>
    </div>
    <dialog className="guest-dialog" ref={editDialog} onClose={() => setEditing(null)} aria-labelledby="edit-heading">{editing ? <><div className="mb-6 flex items-center justify-between gap-3"><h2 id="edit-heading" className="text-2xl font-semibold tracking-tight">{ptBR.account.editSong}</h2><button className="btn !px-3" type="button" aria-label={copy.close} onClick={() => editDialog.current?.close()}><Icon name="close" /></button></div><form className="grid gap-4" onSubmit={saveEdit} key={editing.songId}><label className="field-label">{copy.songTitle}<input autoFocus className="field" name="title" defaultValue={editing.title} required /></label><label className="field-label">{copy.artist}<input className="field" name="artist" defaultValue={editing.artist} required /></label><label className="field-label">{copy.songGenre}<select aria-label={copy.songGenre} className="field" name="genre" defaultValue={editing.genre ?? ''} disabled={genreLoading || genreFailed}><option value="">{copy.unclassified}</option>{editing.genre && !genres.some(item => item.name === editing.genre) ? <option value={editing.genre}>{editing.genre}</option> : null}{genres.map(item => <option value={item.name} key={item.genreId}>{item.name}</option>)}</select></label><fieldset><legend className="mb-2 text-sm font-medium">{ptBR.account.duration}</legend><div className="grid grid-cols-2 gap-3"><label className="field-label">{ptBR.account.durationMinutes}<input className="field" name="minutes" type="number" inputMode="numeric" min="0" step="1" defaultValue={editing.durationSeconds === null ? '' : Math.floor(editing.durationSeconds / 60)} /></label><label className="field-label">{ptBR.account.durationSeconds}<input className="field" name="seconds" type="number" inputMode="numeric" min="0" max="59" step="1" defaultValue={editing.durationSeconds === null ? '' : editing.durationSeconds % 60} /></label></div></fieldset>{editError ? <p role="alert" className="guest-error">{editError}</p> : null}<div className="mt-2 grid grid-cols-2 gap-3"><button type="button" className="btn" onClick={() => editDialog.current?.close()}>{ptBR.account.cancel}</button><button type="submit" className="btn-primary">{ptBR.account.save}</button></div></form></> : null}</dialog>
    <section className="print-sheet hidden" aria-label={copy.printHeading}>{bandLogo ? <Image src={bandLogo} alt={copy.logoPrint} unoptimized width={128} height={64} className="print-logo" /> : null}<h1>{repertoireTitle.trim() || copy.defaultRepertoireTitle}</h1><p>{message(copy.durationLabel, { minutes: duration, sets: setCount })}</p>{sets.map(set => <section key={set.setNumber}><h2>{message(copy.setHeading, { number: set.setNumber })}</h2><p>{message(copy.setDurationSummary, { minutes: set.durationMinutes, count: set.targetSongCount })}</p><ol>{plannedSongs.filter(item => item.setNumber === set.setNumber).map(item => <li key={item.songId}><strong>{formatSongTitleForPrint(item.song.title, ptBR.locale)}</strong> — {item.song.artist}<small>{item.stage !== undefined ? ptBR.screen.stageOrder[item.stage] : ''}</small></li>)}</ol></section>)}</section>
  </main>;
}
