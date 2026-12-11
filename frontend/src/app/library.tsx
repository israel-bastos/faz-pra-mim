import { useEffect, useRef, useState } from 'react';
import { ActivityIndicator, FlatList, Modal, Pressable, ScrollView, StyleSheet, Text, TextInput, View, useWindowDimensions } from 'react-native';
import { router } from 'expo-router';
import * as DocumentPicker from 'expo-document-picker';
import { ApiFailure, api, Genre, RepertoireSnapshot, SavedRepertoire, Song, SongPage } from '../api';
import { accountCopy, AppButton, AppField, AppLink, AppSectionHeading, errorMessage, InlineMessage } from '../components/account-ui';
import { getMessageCatalog, Language, message } from '../i18n';
import { getStagesForSet, isShowDurationValid, reorderItem } from '../planner-rules';
import { calculateRepertoireMetrics } from '../repertoire-metrics';
import { SafeAreaView } from 'react-native-safe-area-context';
import { FontAwesomeIcon } from '@fortawesome/react-native-fontawesome';
import { faPenToSquare } from '@fortawesome/free-solid-svg-icons/faPenToSquare';
import { faTrashCan } from '@fortawesome/free-solid-svg-icons/faTrashCan';
import { faFileLines } from '@fortawesome/free-solid-svg-icons/faFileLines';
import { faXmark } from '@fortawesome/free-solid-svg-icons/faXmark';

type SongDraft = { title: string; artist: string; author: string; genre: string; minutes: string; seconds: string };
type PlannedSong = { song: Song; stage: number | null; setNumber: number };
type AiPlannedSong = { song: Song; stage: number; setNumber: number };
const emptyDraft: SongDraft = { title: '', artist: '', author: '', genre: '', minutes: '', seconds: '' };
const text = getMessageCatalog(Language.PORTUGUESE_BRAZIL).account;
const screenCopy = getMessageCatalog(Language.PORTUGUESE_BRAZIL).screen;
const timeLabel = (seconds: number) => `${Math.floor(seconds / 60)}${text.minutesAbbreviation} ${String(seconds % 60).padStart(2, '0')}${text.secondsAbbreviation}`;
const showDurations = [60, 120, 180] as const;
const setCounts = [1, 2, 3] as const;

function SongAction({ kind, label, onPress }: { kind: 'edit' | 'delete'; label: string; onPress: () => void }) {
  return <Pressable accessibilityRole="button" accessibilityLabel={label} onPress={onPress} style={styles.songAction}>
    <FontAwesomeIcon icon={kind === 'edit' ? faPenToSquare : faTrashCan} size={16} color="#23745B" />
  </Pressable>;
}

export default function LibraryScreen() {
  const { width } = useWindowDimensions();
  const wide = width >= 1040;
  const [songs, setSongs] = useState<SongPage | null>(null);
  const [allLibrarySongs, setAllLibrarySongs] = useState<Song[]>([]);
  const [genres, setGenres] = useState<Genre[]>([]);
  const [plannedSongs, setPlannedSongs] = useState<PlannedSong[]>([]);
  const [songStages, setSongStages] = useState<Record<string, number>>({});
  const [plannerLoaded, setPlannerLoaded] = useState(false);
  const [workspaceLoaded, setWorkspaceLoaded] = useState(false);
  const [workspaceError, setWorkspaceError] = useState('');
  const [plannerSaving, setPlannerSaving] = useState(false);
  const [savedRepertoires, setSavedRepertoires] = useState<SavedRepertoire[]>([]);
  const [occurrences, setOccurrences] = useState<RepertoireSnapshot[]>([]);
  const [metricsView, setMetricsView] = useState<'frequent' | 'stale'>('frequent');
  const [manualRepertoireTitle, setManualRepertoireTitle] = useState('');
  const [aiRepertoireTitle, setAiRepertoireTitle] = useState('');
  const [selectedSavedId, setSelectedSavedId] = useState<string | null>(null);
  const [savedRepertoireSaving, setSavedRepertoireSaving] = useState(false);
  const [savedRepertoireDeleting, setSavedRepertoireDeleting] = useState(false);
  const [confirmSavedRepertoireDelete, setConfirmSavedRepertoireDelete] = useState(false);
  const [selectedTitle, setSelectedTitle] = useState('');
  const [replacementForSong, setReplacementForSong] = useState<string | null>(null);
  const [replacementSearch, setReplacementSearch] = useState('');
  const [selectedSnapshot, setSelectedSnapshot] = useState<RepertoireSnapshot | null>(null);
  const [activeSection, setActiveSection] = useState<'library' | 'manual' | 'ai'>('library');
  const [librarySearch, setLibrarySearch] = useState('');
  const [selectedLibraryGenre, setSelectedLibraryGenre] = useState('');
  const [page, setPage] = useState(0);
  const [attempt, setAttempt] = useState(0);
  const [draft, setDraft] = useState<SongDraft>(emptyDraft);
  const [editing, setEditing] = useState<string | null>(null);
  const [manualSongFormOpen, setManualSongFormOpen] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState<string | null>(null);
  const [pendingFile, setPendingFile] = useState<{ blob: Blob; name: string } | null>(null);
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [musicBrainzBusy, setMusicBrainzBusy] = useState(false);
  const [showDuration, setShowDuration] = useState('60');
  const [showGenre, setShowGenre] = useState('');
  const [selectedSetCount, setSetCount] = useState<1 | 2 | 3>(2);
  const [showNotes, setShowNotes] = useState('');
  const [showIntention, setShowIntention] = useState('');
  const [aiDuration, setAiDuration] = useState('60');
  const [aiSetCount, setAiSetCount] = useState<1 | 2 | 3>(2);
  const [aiGenre, setAiGenre] = useState('');
  const [aiNotes, setAiNotes] = useState('');
  const [aiIntention, setAiIntention] = useState('');
  const [aiSongs, setAiSongs] = useState<AiPlannedSong[]>([]);
  const [aiLoaded, setAiLoaded] = useState(false);
  const [aiGenerating, setAiGenerating] = useState(false);
  const [aiSaving, setAiSaving] = useState(false);
  const [musicBrainzProgress, setMusicBrainzProgress] = useState({ completed: 0, total: 0 });
  const [unmatchedSongs, setUnmatchedSongs] = useState<Song[]>([]);
  const plannerSaveTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const plannerSaveQueue = useRef<Promise<unknown>>(Promise.resolve());
  const latestPlannerDraft = useRef<Parameters<typeof api.saveRepertoireDraft>[0]>({
    durationMinutes: 60, setCount: 2, genre: null, notes: null, intention: null, songs: [],
  });
  const plannerLoadedRef = useRef(false);
  const musicBrainzQueue = useRef<Song[]>([]);
  const queuedSongIds = useRef(new Set<string>());
  const attemptedSongIds = useRef(new Set<string>());
  const unmatchedById = useRef(new Map<string, Song>());
  const processingMusicBrainzQueue = useRef(false);
  const pausedMusicBrainzQueue = useRef(false);
  const initialScanStarted = useRef(false);

  const savePlannerDraft = (input: Parameters<typeof api.saveRepertoireDraft>[0]) => {
    const savingDraft = plannerSaveQueue.current.then(() => api.saveRepertoireDraft(input));
    plannerSaveQueue.current = savingDraft.catch(() => undefined);
    return savingDraft;
  };

  const listAllSongs = async () => {
    const firstPage = await api.songs(0, 100);
    const allSongs = [...firstPage.content];
    for (let index = 1; index < firstPage.totalPages; index += 1) {
      const nextPage = await api.songs(index, 100);
      allSongs.push(...nextPage.content);
    }
    return allSongs;
  };

  const processMusicBrainzQueue = async () => {
    if (processingMusicBrainzQueue.current || pausedMusicBrainzQueue.current) return;
    processingMusicBrainzQueue.current = true;
    setMusicBrainzBusy(true);
    try {
      while (musicBrainzQueue.current.length) {
        const song = musicBrainzQueue.current.shift()!;
        queuedSongIds.current.delete(song.songId);
        attemptedSongIds.current.add(song.songId);
        try {
          const linked = await api.autoLinkMusicBrainz(song.songId);
          if (linked) {
            unmatchedById.current.delete(song.songId);
            setSongs(current => current ? { ...current, content: current.content.map(item => item.songId === linked.songId ? linked : item) } : current);
            setAllLibrarySongs(current => current.map(item => item.songId === linked.songId ? linked : item));
          } else {
            unmatchedById.current.set(song.songId, song);
          }
          setMusicBrainzProgress(current => ({ ...current, completed: current.completed + 1 }));
        } catch (failure) {
          attemptedSongIds.current.delete(song.songId);
          musicBrainzQueue.current.unshift(song);
          queuedSongIds.current.add(song.songId);
          pausedMusicBrainzQueue.current = true;
          setError(errorMessage(failure));
          break;
        }
      }
    } finally {
      processingMusicBrainzQueue.current = false;
      setMusicBrainzBusy(false);
      if (!pausedMusicBrainzQueue.current && musicBrainzQueue.current.length) void processMusicBrainzQueue();
      else if (!pausedMusicBrainzQueue.current) setUnmatchedSongs([...unmatchedById.current.values()]);
    }
  };

  const enqueueMusicBrainz = (items: Song[], retry = false) => {
    const pending = items.filter(song => {
      if (song.musicBrainzRecordingId) return false;
      if (retry) attemptedSongIds.current.delete(song.songId);
      return !attemptedSongIds.current.has(song.songId) && !queuedSongIds.current.has(song.songId);
    });
    if (!pending.length) return;
    musicBrainzQueue.current.push(...pending);
    pending.forEach(song => queuedSongIds.current.add(song.songId));
    setMusicBrainzProgress(current => ({ ...current, total: current.total + pending.length }));
    void processMusicBrainzQueue();
  };

  useEffect(() => {
    let active = true;
    api.songs(page, 100).then(async result => {
      if (!active) return;
      setSongs(result);
      if (!initialScanStarted.current) {
        const allSongs = await listAllSongs();
        setAllLibrarySongs(allSongs);
        setSongStages(Object.fromEntries(allSongs.filter(song => song.stage !== null).map(song => [song.songId, song.stage!])));
        enqueueMusicBrainz(allSongs);
        const savedDraft = await api.repertoireDraft();
        const songById = new Map(allSongs.map(song => [song.songId, song]));
        setShowDuration(String(savedDraft.durationMinutes));
        setSetCount(savedDraft.setCount as 1 | 2 | 3);
        setShowGenre(savedDraft.genre || '');
        setShowNotes(savedDraft.notes || '');
        setShowIntention(savedDraft.intention || '');
        setPlannedSongs(savedDraft.songs.flatMap(item => {
          const song = songById.get(item.songId);
          return song ? [{ song, stage: song.stage, setNumber: item.setNumber }] : [];
        }));
        setPlannerLoaded(true);
        setSavedRepertoires(await api.savedRepertoires());
        setOccurrences(await api.repertoireSnapshots());
        const aiDraft = await api.aiRepertoireDraft();
        setAiDuration(String(aiDraft.durationMinutes)); setAiSetCount(aiDraft.setCount as 1 | 2 | 3);
        setAiGenre(aiDraft.genre || ''); setAiNotes(aiDraft.notes || ''); setAiIntention(aiDraft.intention || '');
        setAiSongs(aiDraft.songs.flatMap(item => { const song = songById.get(item.songId); return song ? [{ song, stage: item.stage, setNumber: item.setNumber }] : []; }));
        setAiLoaded(true);
        initialScanStarted.current = true;
        setWorkspaceLoaded(true);
        setWorkspaceError('');
      } else enqueueMusicBrainz(result.content);
    }).catch(failure => {
      if (!active) return;
      if (failure instanceof ApiFailure && failure.code === 'INVALID_CREDENTIALS') router.replace('/login');
      else {
        const messageText = errorMessage(failure);
        setError(messageText);
        if (!workspaceLoaded) setWorkspaceError(messageText);
      }
    }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [page, attempt]);

  useEffect(() => {
    api.genres().then(setGenres).catch(() => setError(screenCopy.genreLoadFailed));
  }, []);

  useEffect(() => {
    latestPlannerDraft.current = {
      durationMinutes: Number(showDuration), setCount: selectedSetCount, genre: showGenre || null,
      notes: showNotes || null, intention: showIntention || null,
      songs: plannedSongs.map(item => ({ songId: item.song.songId, setNumber: item.setNumber })),
    };
    plannerLoadedRef.current = plannerLoaded;
  }, [plannerLoaded, showDuration, selectedSetCount, showGenre, showNotes, showIntention, plannedSongs]);

  useEffect(() => {
    if (!aiLoaded || aiGenerating) return;
    const timer = setTimeout(() => {
      api.saveAiRepertoireDraft({ durationMinutes: Number(aiDuration), setCount: aiSetCount, genre: aiGenre || null,
        notes: aiNotes || null, intention: aiIntention || null,
        songs: aiSongs.map(item => ({ songId: item.song.songId, stage: item.stage, setNumber: item.setNumber })) }).catch(failure => setError(errorMessage(failure)));
    }, 350);
    return () => clearTimeout(timer);
  }, [aiLoaded, aiGenerating, aiDuration, aiSetCount, aiGenre, aiNotes, aiIntention, aiSongs]);

  const generateAiSuggestion = async () => {
    if (!isShowDurationValid(aiDuration)) { setError(screenCopy.durationRange); return; }
    setError(''); setAiGenerating(true);
    try {
      await api.saveAiRepertoireDraft({ durationMinutes: Number(aiDuration), setCount: aiSetCount, genre: aiGenre || null, notes: aiNotes || null, intention: aiIntention || null, songs: aiSongs.map(item => ({ songId: item.song.songId, stage: item.stage, setNumber: item.setNumber })) });
      const generated = await api.generateAiRepertoire();
      const byId = new Map(allLibrarySongs.map(song => [song.songId, song]));
      setAiSongs(generated.songs.flatMap(item => { const song = byId.get(item.songId); return song ? [{ song, stage: item.stage, setNumber: item.setNumber }] : []; }));
      setNotice(screenCopy.aiSuggestionReady);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setAiGenerating(false); }
  };

  const saveAiSnapshot = async () => {
    if (!aiRepertoireTitle.trim() || aiRepertoireTitle.trim().length > 100) { setError(screenCopy.invalidRepertoireTitle); return; }
    setError(''); setAiSaving(true);
    try {
      await api.saveAiRepertoireDraft({ durationMinutes: Number(aiDuration), setCount: aiSetCount, genre: aiGenre || null, notes: aiNotes || null, intention: aiIntention || null, songs: aiSongs.map(item => ({ songId: item.song.songId, stage: item.stage, setNumber: item.setNumber })) });
      const snapshot = await api.saveAiRepertoireSnapshot(aiRepertoireTitle); setSavedRepertoires(current => [snapshot, ...current]); setSelectedSnapshot(snapshot); setSelectedSavedId(snapshot.repertoireId); setSelectedTitle(snapshot.title); setAiRepertoireTitle(''); setNotice(screenCopy.snapshotSaved);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setAiSaving(false); }
  };

  const changeAiSetCount = (count: 1 | 2 | 3) => {
    setAiSetCount(count);
    setAiSongs(current => current.map(item => {
      const sets = Array.from({ length: count }, (_, index) => index + 1);
      const availableStages = [...new Set(sets.flatMap(set => getStagesForSet(set, count)))];
      const stage = availableStages.includes(item.stage) ? item.stage : availableStages.sort((a, b) => Math.abs(a - item.stage) - Math.abs(b - item.stage))[0];
      const validSets = sets.filter(set => getStagesForSet(set, count).includes(stage));
      return { ...item, stage, setNumber: validSets.includes(item.setNumber) ? item.setNumber : validSets[0] };
    }));
  };

  useEffect(() => {
    if (!plannerLoaded) return;
    if (plannerSaveTimer.current) clearTimeout(plannerSaveTimer.current);
    plannerSaveTimer.current = setTimeout(() => {
      setPlannerSaving(true);
      savePlannerDraft(latestPlannerDraft.current).then(() => setNotice(screenCopy.draftSaved)).catch(failure => setError(errorMessage(failure)))
        .finally(() => setPlannerSaving(false));
    }, 500);
    return () => { if (plannerSaveTimer.current) clearTimeout(plannerSaveTimer.current); };
  }, [plannerLoaded, showDuration, selectedSetCount, showGenre, showNotes, showIntention, plannedSongs]);

  useEffect(() => () => {
    if (plannerSaveTimer.current) clearTimeout(plannerSaveTimer.current);
    if (plannerLoadedRef.current) void savePlannerDraft(latestPlannerDraft.current).catch(() => undefined);
  }, []);

  const saveSong = async () => {
    setSaving(true); setError(''); setNotice('');
    const minutes = draft.minutes.trim() ? Number(draft.minutes) : 0;
    const seconds = draft.seconds.trim() ? Number(draft.seconds) : 0;
    if (!Number.isInteger(minutes) || !Number.isInteger(seconds) || seconds < 0 || seconds > 59 || minutes < 0) {
      setError(accountCopy.invalidDuration); setSaving(false); return;
    }
    const total = minutes * 60 + seconds;
    if ((draft.minutes || draft.seconds) && total <= 0) {
      setError(accountCopy.invalidDuration); setSaving(false); return;
    }
    const previousSong = editing ? songs?.content.find(item => item.songId === editing) : undefined;
    const song = { title: draft.title, artist: draft.artist, author: draft.author || null, genre: draft.genre || null, durationSeconds: total || null, stage: previousSong?.stage ?? null };
    try {
      const savedSong = editing ? await api.updateSong(editing, song) : await api.addSong(song);
      const shouldSearchMetadata = !editing || previousSong?.title !== savedSong.title || previousSong?.artist !== savedSong.artist;
      setDraft(emptyDraft); setEditing(null); setManualSongFormOpen(false); setNotice(accountCopy.saved);
      const result = await api.songs(page, 100); setSongs(result);
      setAllLibrarySongs(current => current.some(item => item.songId === savedSong.songId)
        ? current.map(item => item.songId === savedSong.songId ? savedSong : item)
        : [...current, savedSong]);
      setPlannedSongs(current => current.map(item => item.song.songId === savedSong.songId ? { ...item, song: savedSong } : item));
      if (savedSong.stage === null) setSongStages(current => { const next = { ...current }; delete next[savedSong.songId]; return next; });
      if (shouldSearchMetadata) enqueueMusicBrainz([savedSong], true);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setSaving(false); }
  };

  const editSong = (song: Song) => {
    setPendingFile(null); setEditing(song.songId); setManualSongFormOpen(false); setError(''); setNotice('');
    const duration = song.durationSeconds;
    setDraft({ title: song.title, artist: song.artist, author: song.author || '', genre: song.genre || '',
      minutes: duration === null ? '' : String(Math.floor(duration / 60)), seconds: duration === null ? '' : String(duration % 60) });
  };

  const toggleManualSongForm = () => {
    if (manualSongFormOpen) {
      setManualSongFormOpen(false); setDraft(emptyDraft); setError('');
      return;
    }
    setPendingFile(null); setDraft(emptyDraft); setError(''); setManualSongFormOpen(true);
  };

  const pickFile = async () => {
    setManualSongFormOpen(false); setEditing(null); setDraft(emptyDraft); setPendingFile(null);
    setError(''); setNotice('');
    try {
      const result = await DocumentPicker.getDocumentAsync({ type: 'text/plain', multiple: false, copyToCacheDirectory: true });
      if (result.canceled) return;
      const asset = result.assets[0];
      if (!asset.name.toLowerCase().endsWith('.txt')) { setError(errorMessage(new ApiFailure('INVALID_IMPORT_FORMAT'))); return; }
      const blob = asset.file || await (await fetch(asset.uri)).blob();
      setPendingFile({ blob, name: asset.name });
    } catch (failure) { setError(errorMessage(failure)); }
  };

  const sendFile = async () => {
    if (!pendingFile) return;
    setSaving(true); setError(''); setNotice('');
    try {
      await api.importSongs(pendingFile.blob, pendingFile.name);
      setPendingFile(null); setNotice(accountCopy.importComplete);
      setPage(0);
      const firstPage = await api.songs(0, 100);
      setSongs(firstPage);
      const allSongs = await listAllSongs();
      setAllLibrarySongs(allSongs);
      enqueueMusicBrainz(allSongs);
    } catch (failure) {
      if (failure instanceof ApiFailure && failure.details?.invalidLines?.length) {
        setError(message(accountCopy.invalidLines, { lines: failure.details.invalidLines.join(', ') }));
      } else setError(errorMessage(failure));
    } finally { setSaving(false); }
  };

  const deleteSong = async (songId: string) => {
    setSaving(true); setError(''); setNotice('');
    try {
      await api.deleteSong(songId);
      setConfirmDelete(null); setNotice(accountCopy.saved); setSongs(await api.songs(page, 100));
      setAllLibrarySongs(current => current.filter(item => item.songId !== songId));
      setPlannedSongs(current => current.filter(item => item.song.songId !== songId));
      setSongStages(current => { const next = { ...current }; delete next[songId]; return next; });
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setSaving(false); }
  };

  const logout = async () => {
    setError('');
    try { await api.logout(); router.replace('/login'); }
    catch (failure) { setError(errorMessage(failure)); }
  };

  const retry = () => {
    setError('');
    setWorkspaceError('');
    if (pausedMusicBrainzQueue.current) {
      pausedMusicBrainzQueue.current = false;
      void processMusicBrainzQueue();
    } else { setLoading(true); setAttempt(value => value + 1); }
  };

  const changePage = (nextPage: number) => {
    setLoading(true);
    setPage(nextPage);
  };

  const saveClassification = async (song: Song, stage: number) => {
    try {
      const updated = await api.updateSong(song.songId, { ...song, stage });
      setSongs(current => current ? { ...current, content: current.content.map(item => item.songId === updated.songId ? updated : item) } : current);
      setAllLibrarySongs(current => current.map(item => item.songId === updated.songId ? updated : item));
      setSongStages(current => ({ ...current, [updated.songId]: stage }));
      setPlannedSongs(current => current.flatMap(item => {
        if (item.song.songId !== updated.songId) return [item];
        const setNumber = Array.from({ length: selectedSetCount }, (_, index) => index + 1)
          .find(candidate => getStagesForSet(candidate, selectedSetCount).includes(stage));
        return setNumber ? [{ ...item, song: updated, stage, setNumber }] : [];
      }));
      setError('');
    } catch (failure) { setError(errorMessage(failure)); }
  };

  const addSongQuickly = (song: Song) => {
    const stage = songStages[song.songId];
    if (stage === undefined) return;
    const setNumber = Array.from({ length: selectedSetCount }, (_, index) => index + 1)
      .find(number => getStagesForSet(number, selectedSetCount).includes(stage));
    if (setNumber === undefined) return;
    setPlannedSongs(current => current.some(item => item.song.songId === song.songId)
      ? current
      : [...current, { song, stage, setNumber }]);
  };

  const removePlannedSong = (songId: string) => {
    setPlannedSongs(current => current.filter(item => item.song.songId !== songId));
  };

  const changePlannedSet = (songId: string, setNumber: number) => {
    setPlannedSongs(current => current.map(item => item.song.songId === songId && item.stage !== null && getStagesForSet(setNumber, selectedSetCount).includes(item.stage)
      ? { ...item, setNumber }
      : item));
  };

  const changeSetCount = (count: 1 | 2 | 3) => {
    const updatedSongs = plannedSongs.flatMap(item => {
      const setNumber = Array.from({ length: count }, (_, index) => index + 1)
        .find(candidate => item.stage !== null && getStagesForSet(candidate, count).includes(item.stage));
      return setNumber ? [{ ...item, setNumber }] : [];
    });
    setSetCount(count);
    setPlannedSongs(updatedSongs);
    if (updatedSongs.length < plannedSongs.length) setNotice(screenCopy.stageNeedsReview);
  };

  const movePlannedSong = (songId: string, direction: -1 | 1) => {
    setPlannedSongs(current => {
      const index = current.findIndex(item => item.song.songId === songId);
      return reorderItem(current, index, direction);
    });
  };

  const buildSetlist = async () => {
    if (!manualRepertoireTitle.trim() || manualRepertoireTitle.trim().length > 100) { setError(screenCopy.invalidRepertoireTitle); return; }
    if (!isShowDurationValid(showDuration)) {
      setError(screenCopy.durationRange);
      return;
    }
    if (!plannedSongs.length) {
      setError(screenCopy.selectSongsFirst);
      return;
    }
    if (plannedSongs.some(item => item.stage === null || !getStagesForSet(item.setNumber, selectedSetCount).includes(item.stage))) {
      setError(screenCopy.completePlanChoice);
      return;
    }
    setError(''); setSaving(true);
    try {
      await savePlannerDraft({
        durationMinutes: Number(showDuration), setCount: selectedSetCount, genre: showGenre || null,
        notes: showNotes || null, intention: showIntention || null,
        songs: plannedSongs.map(item => ({ songId: item.song.songId, setNumber: item.setNumber })),
      });
      const snapshot = await api.saveRepertoireSnapshot(manualRepertoireTitle);
      setSavedRepertoires(current => [snapshot, ...current]);
      setSelectedSnapshot(snapshot);
      setSelectedSavedId(snapshot.repertoireId);
      setSelectedTitle(snapshot.title);
      setNotice(screenCopy.snapshotSaved);
      setManualRepertoireTitle('');
    } catch (failure) { setError(errorMessage(failure) || screenCopy.snapshotSaveFailed); }
    finally { setSaving(false); }
  };

  const printSnapshot = (snapshot: RepertoireSnapshot) => {
    const escapeHtml = (value: string) => value.replace(/[&<>"']/g, character => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[character]!);
    const popup = window.open('', '_blank');
    if (!popup) { setError(screenCopy.exportBlocked); return; }
    const groups = Array.from({ length: snapshot.setCount }, (_, index) => {
      const setNumber = index + 1;
      const songsInSet = snapshot.songs.filter(song => song.setNumber === setNumber);
      return `<section><h2>${escapeHtml(message(screenCopy.setOne, { number: setNumber }))}</h2><ol>${songsInSet.map(song => `<li><strong>${escapeHtml(song.title)}</strong><span>${escapeHtml(song.artist)}</span>${song.stage === null ? '' : `<small>${escapeHtml(screenCopy.stageOrder[song.stage])}</small>`}</li>`).join('')}</ol></section>`;
    }).join('');
    popup.document.write(`<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><title>${escapeHtml(snapshot.title)}</title><style>body{font:16px system-ui,sans-serif;color:#253a34;max-width:760px;margin:40px auto;padding:0 24px}h1{margin-bottom:8px}header{border-bottom:1px solid #dce5dc;padding-bottom:20px;margin-bottom:28px}header p{color:#56675f}section{break-inside:avoid;margin:26px 0}li{padding:9px 0}li span,li small{display:block;color:#56675f;margin-top:3px}footer{white-space:pre-wrap;border-top:1px solid #dce5dc;padding-top:16px;margin-top:30px}@media print{body{margin:0 auto;padding:0 12mm}}</style></head><body><header><h1>${escapeHtml(snapshot.title)}</h1><p>${escapeHtml(message(screenCopy.printSnapshotMeta, { date: new Date(snapshot.createdAt).toLocaleDateString('pt-BR'), duration: snapshot.durationMinutes, sets: snapshot.setCount }))}${snapshot.genre ? ` · ${escapeHtml(snapshot.genre)}` : ''}</p></header>${groups}${snapshot.notes ? `<footer>${escapeHtml(snapshot.notes)}</footer>` : ''}<script>window.onload=()=>window.print()</script></body></html>`);
    popup.document.close();
  };

  const saveRepertoireChanges = async () => {
    if (!selectedSavedId || !selectedSnapshot) return;
    if (!selectedTitle.trim() || selectedTitle.trim().length > 100) { setError(screenCopy.invalidRepertoireTitle); return; }
    setSavedRepertoireSaving(true); setError(''); setNotice('');
    try {
      const updated = await api.updateSavedRepertoire(selectedSavedId, {
        title: selectedTitle.trim(), songs: selectedSnapshot.songs.map(song => ({ songId: song.songId, setNumber: song.setNumber })),
      });
      setSavedRepertoires(current => current.map(item => item.repertoireId === selectedSavedId ? updated : item));
      setSelectedSnapshot(updated); setNotice(screenCopy.savedRepertoireUpdated);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setSavedRepertoireSaving(false); }
  };

  const removeSavedRepertoire = async () => {
    if (!selectedSavedId) return;
    setSavedRepertoireDeleting(true); setError(''); setNotice('');
    try {
      await api.deleteSavedRepertoire(selectedSavedId);
      setSavedRepertoires(current => current.filter(item => item.repertoireId !== selectedSavedId));
      setSelectedSnapshot(null); setSelectedSavedId(null); setConfirmSavedRepertoireDelete(false); setNotice(screenCopy.savedRepertoireDeleted);
    } catch (failure) { setError(errorMessage(failure)); }
    finally { setSavedRepertoireDeleting(false); }
  };

  const reorderSavedSong = (songId: string, direction: -1 | 1) => {
    setSelectedSnapshot(current => {
      if (!current) return current;
      const index = current.songs.findIndex(song => song.songId === songId);
      const target = current.songs[index + direction];
      if (!target || target.setNumber !== current.songs[index].setNumber) return current;
      const songs = [...current.songs]; [songs[index], songs[index + direction]] = [songs[index + direction], songs[index]];
      return { ...current, songs };
    });
  };

  const replaceSavedSong = (songId: string) => {
    if (!selectedSnapshot || !replacementForSong) return;
    setSelectedSnapshot({ ...selectedSnapshot, songs: selectedSnapshot.songs.map(song => song.songId === replacementForSong
      ? { ...song, songId, title: allLibrarySongs.find(item => item.songId === songId)!.title, artist: allLibrarySongs.find(item => item.songId === songId)!.artist,
          durationSeconds: allLibrarySongs.find(item => item.songId === songId)!.durationSeconds }
      : song) });
    setReplacementForSong(null); setReplacementSearch('');
  };

  const matchingLibrarySongs = librarySearch.trim()
    ? allLibrarySongs.filter(song => {
      const matchesGenre = !selectedLibraryGenre || song.genre?.toLocaleLowerCase() === selectedLibraryGenre.toLocaleLowerCase();
      const query = librarySearch.toLocaleLowerCase().trim();
      return matchesGenre && `${song.title} ${song.artist}`.toLocaleLowerCase().includes(query);
    })
    : [];

  return <SafeAreaView style={styles.appRoot}>
    <View style={[styles.appHeader, width < 600 ? styles.appHeaderSmall : null]}>
      <View style={styles.brand}><View style={styles.brandIcon}><Text style={styles.brandNote}>♫</Text></View><Text style={styles.brandText}>{screenCopy.brandName}<Text style={styles.brandDot}>.</Text></Text></View>
      <View style={styles.headerActions}><AppLink label={accountCopy.profile} onPress={() => router.push('/profile')} /><AppLink label={accountCopy.logout} onPress={logout} /></View>
    </View>
    <ScrollView contentContainerStyle={styles.page} keyboardShouldPersistTaps="handled">
      <View style={[styles.main, width < 600 ? styles.mainSmall : null]}>
        <View style={styles.intro}>
          <Text style={styles.eyebrow}>{screenCopy.eyebrow}</Text>
          <Text style={[styles.title, width < 600 ? styles.titleSmall : null]}>{screenCopy.titleStart} <Text style={styles.titleAccent}>{screenCopy.titleAccent}</Text></Text>
          <Text style={styles.subtitle}>{screenCopy.subtitle}</Text>
        </View>
        <View style={styles.sectionTabs} accessibilityRole="tablist" accessibilityLabel={screenCopy.librarySection}>
          {(['library', 'manual', 'ai'] as const).map((section, index) => {
            const label = section === 'library' ? screenCopy.librarySection : section === 'manual' ? screenCopy.manualSection : screenCopy.aiSection;
            return <Pressable key={section} accessibilityRole="tab" accessibilityState={{ selected: activeSection === section }} onPress={() => setActiveSection(section)} style={[styles.sectionTab, activeSection === section ? styles.sectionTabActive : null]}><Text style={[styles.sectionTabText, activeSection === section ? styles.sectionTabTextActive : null]}><Text style={styles.sectionTabNumber}>0{index + 1}  </Text>{label}</Text></Pressable>;
          })}
        </View>
        {workspaceError ? <View style={styles.card}><InlineMessage error>{workspaceError}</InlineMessage><AppButton label={accountCopy.retry} secondary onPress={retry} /></View> : null}
        {activeSection === 'ai' ? <View style={styles.aiLayout}>
          <View style={styles.card}>
            <AppSectionHeading number="03" title={screenCopy.aiSection} subtitle={screenCopy.aiSectionSubtitle} />
            <View style={styles.aiNotice}><Text style={styles.aiNoticeTitle}>{screenCopy.aiUsesLibraryTitle}</Text><Text style={styles.body}>{screenCopy.aiUsesLibraryDescription}</Text></View>
            <Text style={styles.label}>{screenCopy.showDuration}</Text>
            <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.showDuration}>{showDurations.map(duration => { const label = duration === 60 ? screenCopy.hoursOne : duration === 120 ? screenCopy.hoursTwo : screenCopy.hoursThree; return <Pressable key={duration} accessibilityRole="radio" accessibilityState={{ selected: aiDuration === String(duration) }} onPress={() => setAiDuration(String(duration))} style={[styles.choiceChip, aiDuration === String(duration) ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, aiDuration === String(duration) ? styles.choiceTextActive : null]}>{label}</Text></Pressable>; })}</View>
            <Text style={styles.label}>{screenCopy.setCount}</Text>
            <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.setCount}>{setCounts.map(count => { const label = count === 1 ? screenCopy.setCountOne : count === 2 ? screenCopy.setCountTwo : screenCopy.setCountThree; return <Pressable key={count} accessibilityRole="radio" accessibilityState={{ selected: aiSetCount === count }} onPress={() => changeAiSetCount(count)} style={[styles.choiceChip, aiSetCount === count ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, aiSetCount === count ? styles.choiceTextActive : null]}>{label}</Text></Pressable>; })}</View>
            <Text style={styles.label}>{screenCopy.showGenre}</Text>
            <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.showGenre}>{genres.map(genre => <Pressable key={genre.genreId} accessibilityRole="radio" accessibilityState={{ selected: aiGenre === genre.name }} onPress={() => setAiGenre(genre.name)} style={[styles.choiceChip, aiGenre === genre.name ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, aiGenre === genre.name ? styles.choiceTextActive : null]}>{genre.name}</Text></Pressable>)}</View>
            <Text style={styles.label}>{screenCopy.showIntention}</Text>
            <TextInput accessibilityLabel={screenCopy.showIntention} placeholder={screenCopy.showIntentionPlaceholder} value={aiIntention} onChangeText={setAiIntention} multiline style={[styles.plannerInput, styles.notesInput]} />
            {error ? <InlineMessage error>{error}</InlineMessage> : <InlineMessage>{notice || screenCopy.aiClassificationHint}</InlineMessage>}
            <AppButton label={screenCopy.generateSuggestion} onPress={generateAiSuggestion} disabled={aiGenerating || !plannerLoaded} />
            {aiSongs.length ? <View style={styles.aiSongs}>
              <Text style={styles.label}>{screenCopy.aiDraftTitle}</Text>
              {aiSongs.map((item, index) => <View key={item.song.songId} style={styles.aiSongRow}>
                <View style={styles.aiSongDetails}><Text style={styles.songTitle}>{String(index + 1).padStart(2, '0')} · {item.song.title}</Text><Text style={styles.meta}>{item.song.artist}</Text><Text style={styles.meta}>{message(accountCopy.durationValue, { value: item.song.durationSeconds === null ? accountCopy.metadataNotAvailable : timeLabel(item.song.durationSeconds) })}</Text>
                  <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={message(screenCopy.classifySong, { title: item.song.title })}>{getStagesForSet(item.setNumber, aiSetCount).map(stage => <Pressable key={stage} accessibilityRole="radio" accessibilityState={{ selected: item.stage === stage }} onPress={() => setAiSongs(current => current.map(entry => entry.song.songId === item.song.songId ? { ...entry, stage } : entry))} style={[styles.choiceChip, item.stage === stage ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, item.stage === stage ? styles.choiceTextActive : null]}>{screenCopy.stageOrder[stage]}</Text></Pressable>)}</View>
                  <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={message(screenCopy.moveSet, { title: item.song.title })}>{Array.from({ length: aiSetCount }, (_, i) => i + 1).filter(set => getStagesForSet(set, aiSetCount).includes(item.stage)).map(set => <Pressable key={set} accessibilityRole="radio" accessibilityState={{ selected: item.setNumber === set }} onPress={() => setAiSongs(current => current.map(entry => entry.song.songId === item.song.songId ? { ...entry, setNumber: set } : entry))} style={[styles.choiceChip, item.setNumber === set ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, item.setNumber === set ? styles.choiceTextActive : null]}>{message(screenCopy.setOne, { number: set })}</Text></Pressable>)}</View>
                </View>
                <View style={styles.aiSongActions}><Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.reorderEarlier, { title: item.song.title })} disabled={!index} onPress={() => setAiSongs(current => reorderItem(current, index, -1))} style={styles.orderButton}><Text style={styles.orderButtonText}>↑</Text></Pressable><Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.reorderLater, { title: item.song.title })} disabled={index === aiSongs.length - 1} onPress={() => setAiSongs(current => reorderItem(current, index, 1))} style={styles.orderButton}><Text style={styles.orderButtonText}>↓</Text></Pressable><Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.removePlannedSong, { title: item.song.title })} onPress={() => setAiSongs(current => current.filter(entry => entry.song.songId !== item.song.songId))} style={styles.orderButton}><Text style={styles.removeButtonText}>×</Text></Pressable></View>
              </View>)}
              <Text style={styles.label}>{screenCopy.repertoireTitle}</Text>
              <TextInput accessibilityLabel={screenCopy.repertoireTitle} placeholder={screenCopy.repertoireTitlePlaceholder} value={aiRepertoireTitle} onChangeText={setAiRepertoireTitle} maxLength={100} style={styles.plannerInput} />
              <AppButton label={aiSaving ? screenCopy.draftSaving : screenCopy.saveSnapshot} onPress={saveAiSnapshot} disabled={aiSaving || aiGenerating} />
            </View> : null}
          </View>
        </View> : null}
        {activeSection !== 'ai' ? <View style={[styles.columns, activeSection === 'manual' ? styles.manualLayout : wide ? styles.columnsWide : null]}>
          {activeSection === 'library' ? <View style={[styles.leftColumn, wide ? styles.leftWide : null]}>
            <View style={styles.card}>
              <AppSectionHeading number="01" title={accountCopy.library} subtitle={accountCopy.librarySubtitle} />
              <InlineMessage>{screenCopy.classificationPreviewNotice}</InlineMessage>
              <View style={styles.form}>
                {pendingFile ? <Pressable accessibilityRole="button" accessibilityLabel={screenCopy.closeImportActivity} onPress={() => setPendingFile(null)} style={styles.manualFormToggle}><Text style={styles.manualFormToggleIcon}>×</Text><Text style={styles.manualFormToggleText}>{screenCopy.closeImportActivity}</Text></Pressable> : <Pressable accessibilityRole="button" accessibilityLabel={manualSongFormOpen ? accountCopy.closeSongForm : accountCopy.addSong}
                  accessibilityState={{ expanded: manualSongFormOpen }} onPress={toggleManualSongForm} style={styles.manualFormToggle}>
                  <Text style={styles.manualFormToggleIcon}>{manualSongFormOpen ? '−' : '+'}</Text>
                  <Text style={styles.manualFormToggleText}>{manualSongFormOpen ? accountCopy.closeSongForm : accountCopy.addSong}</Text>
                </Pressable>}
                {manualSongFormOpen ? <>
                  <View><Text style={styles.sectionTitle}>{screenCopy.addSongs}</Text><Text style={styles.body}>{accountCopy.libraryFormSubtitle}</Text></View>
                  <AppField label={accountCopy.title} value={draft.title} onChangeText={title => setDraft({ ...draft, title })} autoCapitalize="sentences" />
                  <AppField label={accountCopy.artist} value={draft.artist} onChangeText={artist => setDraft({ ...draft, artist })} autoCapitalize="words" />
                  <AppField label={accountCopy.author} value={draft.author} onChangeText={author => setDraft({ ...draft, author })} autoCapitalize="words" />
                  <Text style={styles.label}>{screenCopy.libraryGenre}</Text>
                  <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.libraryGenre}>
                    <Pressable accessibilityRole="radio" accessibilityState={{ selected: !draft.genre }} onPress={() => setDraft({ ...draft, genre: '' })} style={[styles.choiceChip, !draft.genre ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, !draft.genre ? styles.choiceTextActive : null]}>{screenCopy.genreUnassigned}</Text></Pressable>
                    {genres.map(genre => <Pressable key={genre.genreId} accessibilityRole="radio" accessibilityState={{ selected: draft.genre === genre.name }} onPress={() => setDraft({ ...draft, genre: genre.name })} style={[styles.choiceChip, draft.genre === genre.name ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, draft.genre === genre.name ? styles.choiceTextActive : null]}>{genre.name}</Text></Pressable>)}
                  </View>
                  <Text style={styles.label}>{accountCopy.duration}</Text>
                  <View style={styles.durationFields}>
                    <View style={styles.durationField}><AppField label={accountCopy.durationMinutes} value={draft.minutes} onChangeText={minutes => setDraft({ ...draft, minutes })} keyboardType="numeric" /></View>
                    <View style={styles.durationField}><AppField label={accountCopy.durationSeconds} value={draft.seconds} onChangeText={seconds => setDraft({ ...draft, seconds })} keyboardType="numeric" /></View>
                  </View>
                  <AppButton label={saving ? accountCopy.sending : accountCopy.addSong} onPress={saveSong} disabled={saving} />
                </> : null}
                {!manualSongFormOpen ? <>
                  <View style={styles.separator} />
                  <AppButton label={accountCopy.upload} secondary onPress={pickFile} disabled={saving} />
                  {pendingFile ? <>
                    <View style={styles.selectedFile}>
                      <View style={styles.selectedFileIcon}><FontAwesomeIcon icon={faFileLines} size={18} color="#23745B" /></View>
                      <View style={styles.selectedFileDetails}>
                        <Text style={styles.selectedFileEyebrow}>{screenCopy.selectedTxtFile}</Text>
                        <Text style={styles.filename} numberOfLines={1} ellipsizeMode="middle">{pendingFile.name}</Text>
                      </View>
                      <Pressable accessibilityRole="button" accessibilityLabel={screenCopy.removeSelectedFile} onPress={() => setPendingFile(null)} style={styles.removeSelectedFile}>
                        <FontAwesomeIcon icon={faXmark} size={15} color="#77837E" />
                      </Pressable>
                    </View>
                    <AppButton label={accountCopy.importTxt} onPress={sendFile} disabled={saving} />
                  </> : null}
                </> : null}
              </View>
              <View style={styles.listSectionHeading}><AppSectionHeading number="02" title={accountCopy.libraryListTitle} subtitle={accountCopy.libraryListSubtitle} /></View>
              {loading ? <View style={styles.loading}><ActivityIndicator color="#23745B" /><Text style={styles.body}>{accountCopy.loading}</Text></View> : null}
              {musicBrainzBusy ? <InlineMessage>{message(accountCopy.musicBrainzLinkingProgress, { completed: musicBrainzProgress.completed, total: musicBrainzProgress.total })}</InlineMessage> : null}
              {error && workspaceLoaded ? <><InlineMessage error>{error}</InlineMessage><AppButton label={accountCopy.retry} secondary onPress={retry} /></> : null}
              {notice ? <InlineMessage>{notice}</InlineMessage> : null}
              {!loading && songs?.content.length === 0 ? <Text style={styles.body}>{accountCopy.emptyLibrary}</Text> : null}
              {(songs?.content || []).map(song => {
                const plannedSong = plannedSongs.find(item => item.song.songId === song.songId);
                const isPlanned = Boolean(plannedSong);
                const isClassified = songStages[song.songId] !== undefined;
                const isStageAvailable = isClassified && Array.from({ length: selectedSetCount }, (_, index) => index + 1)
                  .some(setNumber => getStagesForSet(setNumber, selectedSetCount).includes(songStages[song.songId]));
                return <View key={song.songId} style={styles.songCard}>
                <View style={styles.songInfo}>
                  <Text style={styles.songTitle}>{song.title}</Text><Text style={styles.body}>{song.artist}</Text>
                  {song.author ? <Text style={styles.meta}>{song.author}</Text> : null}
                  <Text style={styles.label}>{screenCopy.songClassification}</Text>
              <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={message(screenCopy.classifySong, { title: song.title })}>{screenCopy.stageOrder.map((stage, stageIndex) => <Pressable key={stage} accessibilityRole="radio" accessibilityLabel={message(screenCopy.classifyOption, { title: song.title, stage })} accessibilityState={{ selected: songStages[song.songId] === stageIndex }} onPress={() => { void saveClassification(song, stageIndex); }} style={[styles.choiceChip, songStages[song.songId] === stageIndex ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, songStages[song.songId] === stageIndex ? styles.choiceTextActive : null]}>{stage}</Text></Pressable>)}</View>
                  {songStages[song.songId] === undefined ? <Text style={styles.meta}>{screenCopy.classificationNotSet}</Text> : null}
                  <Text style={styles.meta}>{message(accountCopy.genreValue, { value: song.genre || accountCopy.metadataNotAvailable })}</Text>
                  <Text style={styles.meta}>{message(accountCopy.durationValue, { value: song.durationSeconds ? timeLabel(song.durationSeconds) : accountCopy.metadataNotAvailable })}</Text>
                  <Text style={song.musicBrainzRecordingId ? styles.metadataConfirmed : styles.metadataUnconfirmed}>{song.musicBrainzRecordingId ? accountCopy.musicBrainzMetadataSource : accountCopy.musicBrainzUnverified}</Text>
                </View>
                <View style={styles.songActions}>
                  <Pressable accessibilityRole="button" accessibilityLabel={isPlanned ? message(screenCopy.addedToWorking, { title: song.title }) : message(screenCopy.quickAddSong, { title: song.title })} disabled={isPlanned || !isStageAvailable} onPress={() => addSongQuickly(song)} style={[styles.libraryAddButton, isPlanned || !isStageAvailable ? styles.libraryAddButtonDisabled : null]}>
                    <Text style={[styles.libraryAddButtonText, isPlanned || !isStageAvailable ? styles.libraryAddButtonTextDisabled : null]}>{isPlanned ? screenCopy.alreadyInWorking : isClassified ? isStageAvailable ? screenCopy.addToWorking : screenCopy.stageUnavailableForSetCount : screenCopy.classifyToAdd}</Text>
                  </Pressable>
                  <SongAction kind="edit" label={accountCopy.editSong} onPress={() => editSong(song)} /><SongAction kind="delete" label={accountCopy.deleteSong} onPress={() => setConfirmDelete(song.songId)} />
                </View>
                {confirmDelete === song.songId ? <View style={styles.confirmBox}>
                  <Text style={styles.confirmMessage}>{accountCopy.confirmDelete}</Text>
                  <View style={styles.confirmActions}>
                    <Pressable accessibilityRole="button" accessibilityLabel={accountCopy.cancel} onPress={() => setConfirmDelete(null)} disabled={saving} style={styles.confirmCancelButton}><Text style={styles.confirmCancelText}>{accountCopy.cancel}</Text></Pressable>
                    <Pressable accessibilityRole="button" accessibilityLabel={accountCopy.deleteSong} onPress={() => { void deleteSong(song.songId); }} disabled={saving} style={[styles.confirmDeleteButton, saving ? styles.confirmButtonDisabled : null]}><Text style={styles.confirmDeleteText}>{accountCopy.deleteSong}</Text></Pressable>
                  </View>
                </View> : null}
                </View>;
              })}
              {songs && songs.totalPages > 1 ? <View style={styles.pagination}><AppButton label={accountCopy.previousPage} secondary disabled={page <= 0} onPress={() => changePage(Math.max(0, page - 1))} /><Text style={styles.meta}>{message(accountCopy.page, { page: page + 1 })}</Text><AppButton label={accountCopy.nextPage} secondary disabled={page + 1 >= songs.totalPages} onPress={() => changePage(page + 1)} /></View> : null}
            </View>
            <View style={styles.card}>
              <AppSectionHeading number="03" title={screenCopy.repertoireHistory} subtitle={screenCopy.repertoireHistoryHelp} />
              {!workspaceLoaded && loading ? <View style={styles.loading}><ActivityIndicator color="#23745B" /><Text style={styles.body}>{accountCopy.loading}</Text></View> : null}
              {!workspaceLoaded && !loading && !workspaceError ? <><InlineMessage error>{accountCopy.connectionError}</InlineMessage><AppButton label={accountCopy.retry} secondary onPress={retry} /></> : null}
              {workspaceLoaded && savedRepertoires.length === 0 ? <Text style={styles.meta}>{screenCopy.emptyRepertoireHistory}</Text> : null}
              {workspaceLoaded ? savedRepertoires.map(snapshot => {
                const date = new Date(snapshot.createdAt).toLocaleDateString('pt-BR');
                return <Pressable key={snapshot.repertoireId} accessibilityRole="button" accessibilityLabel={message(screenCopy.viewSnapshot, { date })} onPress={() => { setSelectedSnapshot(snapshot); setSelectedSavedId(snapshot.repertoireId); setSelectedTitle(snapshot.title); }} style={styles.historyRow}>
                  <Text style={styles.songTitle}>{message(screenCopy.savedRepertoireSummary, { title: snapshot.title, date, duration: snapshot.durationMinutes, songs: snapshot.songs.length })}</Text>
                  {snapshot.genre ? <Text style={styles.meta}>{snapshot.genre}</Text> : null}
                </Pressable>;
              }) : null}
            </View>
            <View style={styles.card}>
              <AppSectionHeading number="04" title={screenCopy.rotationMetrics} subtitle={screenCopy.rotationMetricsHelp} />
              {!workspaceLoaded && loading ? <View style={styles.loading}><ActivityIndicator color="#23745B" /><Text style={styles.body}>{accountCopy.loading}</Text></View> : null}
              {!workspaceLoaded && !loading && !workspaceError ? <><InlineMessage error>{accountCopy.connectionError}</InlineMessage><AppButton label={accountCopy.retry} secondary onPress={retry} /></> : null}
              {workspaceLoaded ? <>
              <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.rotationMetrics}>
                {(['frequent', 'stale'] as const).map(view => <Pressable key={view} accessibilityRole="radio" accessibilityState={{ selected: metricsView === view }} onPress={() => setMetricsView(view)} style={[styles.choiceChip, metricsView === view ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, metricsView === view ? styles.choiceTextActive : null]}>{view === 'frequent' ? screenCopy.frequentRotation : screenCopy.staleRotation}</Text></Pressable>)}
              </View>
              {(() => {
                const metrics = calculateRepertoireMetrics(allLibrarySongs, occurrences);
                const songsToShow = metricsView === 'frequent' ? metrics.frequentSongs : metrics.staleSongs;
                const artistsToShow = metricsView === 'frequent' ? metrics.frequentArtists : metrics.staleArtists;
                const renderMetric = (item: typeof songsToShow[number] | typeof artistsToShow[number], artist = false) => <View key={`${artist ? 'artist' : 'song'}-${item.key}`} style={styles.historyRow}>
                  <Text style={styles.songTitle}>{item.label}</Text>
                  <Text style={styles.meta}>{message(screenCopy.metricAppearances, { count: item.count })}{item.songCount === undefined ? '' : ` · ${message(screenCopy.artistSongCount, { count: item.songCount })}`}{item.lastAppearance ? ` · ${message(screenCopy.lastAppearance, { date: new Date(item.lastAppearance).toLocaleDateString('pt-BR') })}` : ` · ${screenCopy.neverRecorded}`}{item.periodicityDays === null ? '' : ` · ${message(screenCopy.periodicity, { days: item.periodicityDays.toFixed(1).replace('.', ',') })}`}</Text>
                  {metricsView === 'frequent' && !artist && item.count === 5 ? <Text style={styles.warningText}>{screenCopy.repetitionAlert}</Text> : null}
                </View>;
                return <View>
                  <Text style={styles.label}>{screenCopy.metricSongs}</Text>
                  {songsToShow.length ? songsToShow.map(item => renderMetric(item)) : <Text style={styles.meta}>{metricsView === 'frequent' ? screenCopy.emptyFrequent : screenCopy.emptyStaleSongs}</Text>}
                  <Text style={styles.label}>{screenCopy.metricArtists}</Text>
                  {artistsToShow.length ? artistsToShow.map(item => renderMetric(item, true)) : <Text style={styles.meta}>{metricsView === 'frequent' ? screenCopy.emptyFrequent : screenCopy.emptyStaleArtists}</Text>}
                </View>;
              })()}
              </> : null}
            </View>
          </View> : null}
          {activeSection === 'manual' ? <View style={styles.rightColumn}>
            <View style={styles.card}>
              <AppSectionHeading number="02" title={screenCopy.showSetupTitle} subtitle={screenCopy.showSetupSubtitle} />
              <Text style={styles.label}>{screenCopy.showDuration}</Text>
              <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.showDuration}>{showDurations.map(duration => {
                const label = duration === 60 ? screenCopy.hoursOne : duration === 120 ? screenCopy.hoursTwo : screenCopy.hoursThree;
                return <Pressable key={duration} accessibilityRole="radio" accessibilityLabel={label} accessibilityState={{ selected: showDuration === String(duration) }} onPress={() => setShowDuration(String(duration))} style={[styles.choiceChip, showDuration === String(duration) ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, showDuration === String(duration) ? styles.choiceTextActive : null]}>{label}</Text></Pressable>;
              })}</View>
              <Text style={styles.body}>{screenCopy.durationRange}</Text>
              <View style={styles.plannerDivider} />
              <Text style={styles.label}>{screenCopy.setCount}</Text>
              <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.setCount}>{setCounts.map(count => {
                const label = count === 1 ? screenCopy.setCountOne : count === 2 ? screenCopy.setCountTwo : screenCopy.setCountThree;
                return <Pressable key={count} accessibilityRole="radio" accessibilityLabel={label} accessibilityState={{ selected: selectedSetCount === count }} onPress={() => changeSetCount(count)} style={[styles.choiceChip, selectedSetCount === count ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, selectedSetCount === count ? styles.choiceTextActive : null]}>{label}</Text></Pressable>;
              })}</View>
              <Text style={styles.body}>{screenCopy.breakDescription}</Text>
            </View>
          </View> : null}
          {activeSection === 'manual' ? <View style={styles.leftColumn}>
            <View style={styles.card}>
              <AppSectionHeading number="02" title={screenCopy.manualSection} subtitle={screenCopy.manualSectionSubtitle} />
              <View style={styles.manualSheetIntro}><Text style={styles.previewEyebrow}>{screenCopy.manualDraftLabel}</Text><Text style={styles.body}>{screenCopy.manualDraftHelp}</Text></View>
              <Text style={styles.label}>{screenCopy.libraryGenreFilter}</Text>
              <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.libraryGenreFilter}>
                <Pressable accessibilityRole="radio" accessibilityState={{ selected: !selectedLibraryGenre }} onPress={() => setSelectedLibraryGenre('')} style={[styles.choiceChip, !selectedLibraryGenre ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, !selectedLibraryGenre ? styles.choiceTextActive : null]}>{screenCopy.allGenres}</Text></Pressable>
                {genres.map(genre => <Pressable key={genre.genreId} accessibilityRole="radio" accessibilityState={{ selected: selectedLibraryGenre === genre.name }} onPress={() => setSelectedLibraryGenre(genre.name)} style={[styles.choiceChip, selectedLibraryGenre === genre.name ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, selectedLibraryGenre === genre.name ? styles.choiceTextActive : null]}>{genre.name}</Text></Pressable>)}
              </View>
              <View style={styles.songPicker}>
                <TextInput accessibilityLabel={screenCopy.searchLibrary} placeholder={screenCopy.searchLibrary} value={librarySearch} onChangeText={setLibrarySearch} style={styles.plannerInput} />
                {librarySearch.trim() ? matchingLibrarySongs.map(song => {
                  const isPlanned = plannedSongs.some(item => item.song.songId === song.songId);
                  const isClassified = songStages[song.songId] !== undefined;
                  const isStageAvailable = isClassified && Array.from({ length: selectedSetCount }, (_, index) => index + 1)
                    .some(setNumber => getStagesForSet(setNumber, selectedSetCount).includes(songStages[song.songId]));
                  return <View key={song.songId} style={styles.pickerSongRow}>
                    <View style={styles.flex}><Text style={styles.songTitle}>{song.title}</Text><Text style={styles.meta}>{song.artist}{song.genre ? ` · ${song.genre}` : ''}</Text><Text style={isClassified ? styles.metadataConfirmed : styles.metadataUnconfirmed}>{isClassified ? screenCopy.stageOrder[songStages[song.songId]] : screenCopy.classifyBeforeAdding}</Text></View>
                    <Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.quickAddSong, { title: song.title })} disabled={isPlanned || !isStageAvailable} onPress={() => addSongQuickly(song)} style={[styles.libraryAddButton, isPlanned || !isStageAvailable ? styles.libraryAddButtonDisabled : null]}><Text style={[styles.libraryAddButtonText, isPlanned || !isStageAvailable ? styles.libraryAddButtonTextDisabled : null]}>{isPlanned ? screenCopy.alreadyInWorking : isClassified ? isStageAvailable ? screenCopy.addToWorking : screenCopy.stageUnavailableForSetCount : screenCopy.classifyToAdd}</Text></Pressable>
                  </View>;
                }) : null}
                {librarySearch.trim() && matchingLibrarySongs.length === 0 ? <Text style={styles.previewEmpty}>{screenCopy.noLibraryMatch}</Text> : null}
                {!librarySearch.trim() ? <Text style={styles.previewEmpty}>{screenCopy.typeToFindSong}</Text> : null}
              </View>
              <View style={styles.sheetPreview}>
                <View style={styles.previewHeading}><View><Text style={styles.previewEyebrow}>{screenCopy.manualDraftLabel}</Text><Text style={styles.previewTitle}>{screenCopy.setlistTitle}</Text></View><Text style={styles.stagePending}>{message(screenCopy.songsCount, { count: plannedSongs.length })}</Text></View>
                {plannedSongs.length === 0 ? <View style={styles.blankSheet}><Text style={styles.blankSheetMark}>♪</Text><Text style={styles.sectionTitle}>{screenCopy.emptyManualDraftTitle}</Text><Text style={styles.previewEmpty}>{screenCopy.emptyManualDraftHelp}</Text></View> : plannedSongs.map((item, index) => <View key={item.song.songId} style={styles.plannedSong}>
                  <View style={styles.previewHeading}><Text style={styles.stageNumber}>{String(index + 1).padStart(2, '0')}</Text><View style={styles.flex}><Text style={styles.songTitle}>{item.song.title}</Text><Text style={styles.body}>{item.song.artist}</Text><Text style={styles.meta}>{item.stage === null ? screenCopy.completePlanChoice : screenCopy.stageOrder[item.stage]}</Text><View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={message(screenCopy.moveSet, { title: item.song.title })}>{Array.from({ length: selectedSetCount }, (_, setIndex) => setIndex + 1).filter(setNumber => item.stage !== null && getStagesForSet(setNumber, selectedSetCount).includes(item.stage)).map(setNumber => <Pressable key={setNumber} accessibilityRole="radio" accessibilityLabel={message(screenCopy.setAssignment, { action: screenCopy.chooseSet, set: message(screenCopy.setOne, { number: setNumber }) })} accessibilityState={{ selected: item.setNumber === setNumber }} onPress={() => changePlannedSet(item.song.songId, setNumber)} style={[styles.choiceChip, styles.setChip, item.setNumber === setNumber ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, item.setNumber === setNumber ? styles.choiceTextActive : null]}>{message(screenCopy.setOne, { number: setNumber })}</Text></Pressable>)}</View></View>
                    <View style={styles.songActions}><Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.reorderEarlier, { title: item.song.title })} disabled={index === 0} onPress={() => movePlannedSong(item.song.songId, -1)} style={[styles.orderButton, index === 0 ? styles.orderButtonDisabled : null]}><Text style={styles.orderButtonText}>↑</Text></Pressable><Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.reorderLater, { title: item.song.title })} disabled={index === plannedSongs.length - 1} onPress={() => movePlannedSong(item.song.songId, 1)} style={[styles.orderButton, index === plannedSongs.length - 1 ? styles.orderButtonDisabled : null]}><Text style={styles.orderButtonText}>↓</Text></Pressable><Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.removePlannedSong, { title: item.song.title })} onPress={() => removePlannedSong(item.song.songId)} style={styles.orderButton}><Text style={styles.removeButtonText}>×</Text></Pressable></View>
                  </View>
                </View>
                )}
              </View>
              {error ? <InlineMessage error>{error}</InlineMessage> : null}
              <Text style={styles.label}>{screenCopy.repertoireTitle}</Text>
              <TextInput accessibilityLabel={screenCopy.repertoireTitle} placeholder={screenCopy.repertoireTitlePlaceholder} value={manualRepertoireTitle} onChangeText={setManualRepertoireTitle} maxLength={100} style={styles.plannerInput} />
              <AppButton label={screenCopy.saveSnapshot} onPress={buildSetlist} disabled={saving || plannerSaving || !manualRepertoireTitle.trim()} />
              {plannerSaving ? <Text style={styles.meta}>{screenCopy.draftSaving}</Text> : null}
            </View>
          </View> : null}
        </View> : null}
      </View>
    </ScrollView>
    <Modal visible={editing !== null} transparent animationType="fade" onRequestClose={() => { setEditing(null); setDraft(emptyDraft); setError(''); }}>
      <View style={styles.modalBackdrop}>
        <View style={styles.metadataModal}>
          <View style={styles.metadataModalHeader}>
            <Text style={styles.sectionTitle}>{accountCopy.editSong}</Text>
            <Pressable accessibilityRole="button" accessibilityLabel={screenCopy.close} onPress={() => { setEditing(null); setDraft(emptyDraft); setError(''); }} style={styles.metadataModalClose}>
              <FontAwesomeIcon icon={faXmark} size={15} color="#59645F" />
            </Pressable>
          </View>
          <ScrollView contentContainerStyle={styles.form} keyboardShouldPersistTaps="handled">
            <Text style={styles.body}>{accountCopy.libraryFormSubtitle}</Text>
            <AppField label={accountCopy.title} value={draft.title} onChangeText={title => setDraft({ ...draft, title })} autoCapitalize="sentences" />
            <AppField label={accountCopy.artist} value={draft.artist} onChangeText={artist => setDraft({ ...draft, artist })} autoCapitalize="words" />
            <AppField label={accountCopy.author} value={draft.author} onChangeText={author => setDraft({ ...draft, author })} autoCapitalize="words" />
            <Text style={styles.label}>{screenCopy.libraryGenre}</Text>
            <View style={styles.choiceRow} accessibilityRole="radiogroup" accessibilityLabel={screenCopy.libraryGenre}>
              <Pressable accessibilityRole="radio" accessibilityState={{ selected: !draft.genre }} onPress={() => setDraft({ ...draft, genre: '' })} style={[styles.choiceChip, !draft.genre ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, !draft.genre ? styles.choiceTextActive : null]}>{screenCopy.genreUnassigned}</Text></Pressable>
              {genres.map(genre => <Pressable key={genre.genreId} accessibilityRole="radio" accessibilityState={{ selected: draft.genre === genre.name }} onPress={() => setDraft({ ...draft, genre: genre.name })} style={[styles.choiceChip, draft.genre === genre.name ? styles.choiceChipActive : null]}><Text style={[styles.choiceText, draft.genre === genre.name ? styles.choiceTextActive : null]}>{genre.name}</Text></Pressable>)}
            </View>
            <Text style={styles.label}>{accountCopy.duration}</Text>
            <View style={styles.durationFields}>
              <View style={styles.durationField}><AppField label={accountCopy.durationMinutes} value={draft.minutes} onChangeText={minutes => setDraft({ ...draft, minutes })} keyboardType="numeric" /></View>
              <View style={styles.durationField}><AppField label={accountCopy.durationSeconds} value={draft.seconds} onChangeText={seconds => setDraft({ ...draft, seconds })} keyboardType="numeric" /></View>
            </View>
            {error ? <InlineMessage error>{error}</InlineMessage> : null}
            <AppButton label={saving ? accountCopy.sending : accountCopy.save} onPress={saveSong} disabled={saving} />
            <AppButton label={accountCopy.cancel} secondary onPress={() => { setEditing(null); setDraft(emptyDraft); setError(''); }} disabled={saving} />
          </ScrollView>
        </View>
      </View>
    </Modal>
    <Modal visible={unmatchedSongs.length > 0 && !musicBrainzBusy} transparent animationType="fade" onRequestClose={() => { unmatchedById.current.clear(); setUnmatchedSongs([]); }}>
      <View style={styles.modalBackdrop}>
        <View style={styles.metadataModal}>
          <View style={styles.metadataModalHeader}>
            <Text style={styles.sectionTitle}>{accountCopy.musicBrainzNotFoundTitle}</Text>
            <Pressable accessibilityRole="button" accessibilityLabel={screenCopy.close} onPress={() => { unmatchedById.current.clear(); setUnmatchedSongs([]); }} style={styles.metadataModalClose}>
              <FontAwesomeIcon icon={faXmark} size={15} color="#59645F" />
            </Pressable>
          </View>
          <Text style={styles.body}>{accountCopy.musicBrainzNotFoundHelp}</Text>
          <FlatList data={unmatchedSongs} keyExtractor={song => song.songId}
            renderItem={({ item }) => <View style={styles.notFoundSong}><Text style={styles.songTitle}>{item.title}</Text><Text style={styles.body}>{item.artist}</Text></View>} />
        </View>
      </View>
    </Modal>
    <Modal visible={selectedSnapshot !== null} animationType="slide" onRequestClose={() => setSelectedSnapshot(null)}>
      <SafeAreaView style={styles.setlistModalRoot}>
        <View style={styles.setlistModalHeader}>
          <View style={styles.flex}><Text style={styles.previewEyebrow}>{screenCopy.savedShowLabel}</Text><Text style={styles.previewTitle}>{selectedSnapshot?.title || screenCopy.setlistTitle}</Text></View>
          <Pressable accessibilityRole="button" accessibilityLabel={screenCopy.close} onPress={() => { setSelectedSnapshot(null); setSelectedSavedId(null); }} style={styles.closeModalButton}><FontAwesomeIcon icon={faXmark} size={19} color="#253A34" /></Pressable>
        </View>
        {selectedSnapshot ? <ScrollView contentContainerStyle={styles.setlistModalContent}>
          {selectedSavedId ? <><Text style={styles.label}>{screenCopy.repertoireTitle}</Text><TextInput accessibilityLabel={screenCopy.repertoireTitle} value={selectedTitle} onChangeText={setSelectedTitle} maxLength={100} style={styles.plannerInput} /></> : null}
          <Text style={styles.body}>{message(screenCopy.printSnapshotMeta, { date: new Date(selectedSnapshot.createdAt).toLocaleDateString('pt-BR'), duration: selectedSnapshot.durationMinutes, sets: selectedSnapshot.setCount })}{selectedSnapshot.genre ? ` · ${selectedSnapshot.genre}` : ''}</Text>
          {Array.from({ length: selectedSnapshot.setCount }, (_, index) => {
            const setNumber = index + 1;
            const songsInSet = selectedSnapshot.songs.filter(song => song.setNumber === setNumber);
            return <View key={setNumber} style={styles.playbackSet}>
              <Text style={styles.playbackSetTitle}>{message(screenCopy.setOne, { number: setNumber })}</Text>
              {songsInSet.length ? songsInSet.map((song, songIndex) => <View key={`${song.songId}-${songIndex}`}>
                <View style={styles.playbackSong}>
                <Text style={styles.stageNumber}>{String(songIndex + 1).padStart(2, '0')}</Text>
                <View style={styles.flex}><Text style={styles.songTitle}>{song.title}</Text><Text style={styles.body}>{song.artist}</Text>{song.stage !== null ? <Text style={styles.meta}>{screenCopy.stageOrder[song.stage]}</Text> : null}</View>
                </View>
                {selectedSavedId ? <View style={styles.choiceRow}>
                  <Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.reorderEarlier, { title: song.title })} onPress={() => reorderSavedSong(song.songId, -1)} style={styles.choiceChip}><Text style={styles.choiceText}>↑</Text></Pressable>
                  <Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.reorderLater, { title: song.title })} onPress={() => reorderSavedSong(song.songId, 1)} style={styles.choiceChip}><Text style={styles.choiceText}>↓</Text></Pressable>
                  <Pressable accessibilityRole="button" accessibilityLabel={message(screenCopy.replaceSong, { title: song.title })} onPress={() => setReplacementForSong(song.songId)} style={styles.choiceChip}><Text style={styles.choiceText}>{screenCopy.replaceSongLabel}</Text></Pressable>
                </View> : null}
              </View>) : <Text style={styles.meta}>{screenCopy.emptySet}</Text>}
            </View>;
          })}
          {replacementForSong && selectedSavedId ? <View><TextInput accessibilityLabel={screenCopy.replacementSearch} placeholder={screenCopy.replacementSearch} value={replacementSearch} onChangeText={setReplacementSearch} style={styles.plannerInput} />
            {allLibrarySongs.filter(song => song.stage === selectedSnapshot.songs.find(item => item.songId === replacementForSong)?.stage &&
              !selectedSnapshot.songs.some(item => item.songId === song.songId) && `${song.title} ${song.artist}`.toLocaleLowerCase().includes(replacementSearch.toLocaleLowerCase())).slice(0, 20).map(song =>
              <Pressable key={song.songId} accessibilityRole="button" onPress={() => replaceSavedSong(song.songId)} style={styles.historyRow}><Text style={styles.songTitle}>{song.title}</Text><Text style={styles.meta}>{song.artist}</Text></Pressable>)}
          </View> : null}
          {selectedSnapshot.notes ? <View style={styles.playbackNotes}><Text style={styles.label}>{screenCopy.showNotesAccessibility}</Text><Text style={styles.body}>{selectedSnapshot.notes}</Text></View> : null}
          {error ? <InlineMessage error>{error}</InlineMessage> : null}
          {notice ? <InlineMessage>{notice}</InlineMessage> : null}
          <View style={styles.playbackActions}><AppButton label={screenCopy.printSetlist} onPress={() => printSnapshot({ ...selectedSnapshot, title: selectedTitle || selectedSnapshot.title })} />{selectedSavedId ? <>
            <AppButton label={savedRepertoireSaving ? accountCopy.sending : screenCopy.updateSavedRepertoire} secondary onPress={saveRepertoireChanges} disabled={savedRepertoireSaving || savedRepertoireDeleting} />
            {confirmSavedRepertoireDelete ? <><InlineMessage>{screenCopy.confirmSavedRepertoireDelete}</InlineMessage><AppButton label={savedRepertoireDeleting ? accountCopy.sending : screenCopy.confirmDeleteSavedRepertoire} onPress={removeSavedRepertoire} disabled={savedRepertoireDeleting || savedRepertoireSaving} /><AppButton label={accountCopy.cancel} secondary onPress={() => setConfirmSavedRepertoireDelete(false)} disabled={savedRepertoireDeleting} /></>
              : <AppButton label={screenCopy.deleteSavedRepertoire} secondary onPress={() => setConfirmSavedRepertoireDelete(true)} disabled={savedRepertoireSaving} />}
          </> : null}<AppButton label={screenCopy.close} secondary onPress={() => { setSelectedSnapshot(null); setSelectedSavedId(null); setConfirmSavedRepertoireDelete(false); }} /></View>
        </ScrollView> : null}
      </SafeAreaView>
    </Modal>
  </SafeAreaView>;
}

const styles = StyleSheet.create({
  appRoot: { flex: 1, backgroundColor: '#F7F9F6' },
  appHeader: { minHeight: 82, paddingHorizontal: 48, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', borderBottomWidth: 1, borderColor: '#E7ECE6', backgroundColor: '#FCFDFB' },
  appHeaderSmall: { minHeight: 72, paddingHorizontal: 20 },
  brand: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  brandIcon: { width: 38, height: 38, borderRadius: 11, backgroundColor: '#E8F1E9', justifyContent: 'center', alignItems: 'center' },
  brandNote: { color: '#23745B', fontSize: 22, fontWeight: '700' },
  brandText: { fontSize: 23, fontWeight: '700', color: '#253A34', letterSpacing: -0.9 },
  brandDot: { color: '#23745B' },
  headerActions: { flexDirection: 'row', alignItems: 'center', gap: 18 },
  page: { flexGrow: 1, paddingBottom: 48 },
  main: { width: '100%', maxWidth: 1260, alignSelf: 'center', paddingHorizontal: 48 },
  mainSmall: { paddingHorizontal: 18 },
  intro: { paddingTop: 43, paddingBottom: 25 },
  eyebrow: { color: '#23745B', fontSize: 10, letterSpacing: 1.6, fontWeight: '700', marginBottom: 13 },
  title: { color: '#253A34', fontSize: 36, fontWeight: '600', letterSpacing: -1.4, lineHeight: 46 },
  titleSmall: { fontSize: 31, lineHeight: 39, letterSpacing: -1 },
  titleAccent: { color: '#23745B' },
  subtitle: { fontSize: 14, lineHeight: 23, color: '#77837E', marginTop: 9, maxWidth: 620 },
  noticeBar: { paddingVertical: 12, paddingHorizontal: 16, borderWidth: 1, borderColor: '#DFEBDD', borderRadius: 10, backgroundColor: '#F0F5EC', marginBottom: 25 },
  noticeBarText: { fontSize: 12, color: '#62755F', lineHeight: 18 },
  sectionTabs: { flexDirection: 'row', gap: 8, borderBottomWidth: 1, borderColor: '#DDE5DC', marginBottom: 24, overflow: 'hidden' },
  sectionTab: { flex: 1, minHeight: 52, alignItems: 'center', justifyContent: 'center', borderBottomWidth: 2, borderColor: 'transparent', paddingHorizontal: 8 },
  sectionTabActive: { borderColor: '#23745B' },
  sectionTabText: { color: '#78847E', fontSize: 13, fontWeight: '600' },
  sectionTabTextActive: { color: '#1D624D' },
  sectionTabNumber: { color: '#9AA79B', fontSize: 10, letterSpacing: 1 },
  aiLayout: { gap: 22 },
  aiSongs: { width: '100%', gap: 12, marginTop: 12 },
  aiSongRow: { width: '100%', minWidth: 0, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12, paddingVertical: 12, borderTopWidth: 1, borderTopColor: '#EDF0E9' },
  aiSongDetails: { flex: 1, minWidth: 0, gap: 4 },
  aiSongActions: { flexDirection: 'row', alignItems: 'center', gap: 8, flexShrink: 0 },
  aiNotice: { gap: 7, padding: 16, backgroundColor: '#F0F5EC', borderRadius: 10, borderWidth: 1, borderColor: '#DFEBDD' },
  aiNoticeTitle: { color: '#1D624D', fontSize: 14, fontWeight: '700' },
  manualSheetIntro: { gap: 5, paddingVertical: 12, paddingHorizontal: 14, borderLeftWidth: 2, borderColor: '#23745B', backgroundColor: '#F5F7F2' },
  songPicker: { gap: 10, padding: 14, borderWidth: 1, borderColor: '#E3E9E2', borderRadius: 10, backgroundColor: '#FAFBF8' },
  pickerSongRow: { flexDirection: 'row', alignItems: 'center', gap: 10, borderTopWidth: 1, borderColor: '#E7ECE6', paddingVertical: 10 },
  sheetPreview: { minHeight: 360, gap: 12, padding: 22, borderWidth: 1, borderColor: '#E8E3D5', backgroundColor: '#FCFAF4' },
  blankSheet: { flex: 1, minHeight: 260, alignItems: 'center', justifyContent: 'center', gap: 9, paddingHorizontal: 20, borderTopWidth: 1, borderColor: '#E8E3D5' },
  blankSheetMark: { color: '#B8C3B3', fontSize: 28, marginBottom: 4 },
  columns: { gap: 24 },
  columnsWide: { flexDirection: 'row', alignItems: 'flex-start' },
  manualLayout: { flexDirection: 'column' },
  leftColumn: { gap: 20, minWidth: 0 },
  leftWide: { flex: 1.2 },
  rightColumn: { gap: 20, minWidth: 0 },
  rightWide: { flex: 1 },
  card: { borderWidth: 1, borderColor: '#E3E9E2', borderRadius: 15, backgroundColor: '#FFFFFF', padding: 24, gap: 16 },
  form: { gap: 10, paddingBottom: 8 },
  manualFormToggle: { minHeight: 46, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 9, paddingHorizontal: 16, borderRadius: 9, backgroundColor: '#23745B' },
  manualFormToggleIcon: { color: '#FFFFFF', fontSize: 21, lineHeight: 23, fontWeight: '500' },
  manualFormToggleText: { color: '#FFFFFF', fontSize: 15, fontWeight: '700' },
  sectionTitle: { color: '#253A34', fontSize: 17, fontWeight: '700', marginBottom: 2 },
  label: { color: '#3D4B45', fontSize: 13, fontWeight: '600' },
  durationFields: { flexDirection: 'row', gap: 10 },
  durationField: { flex: 1 },
  separator: { height: 1, backgroundColor: '#E2E7E3', marginVertical: 6 },
  plannerInput: { flexGrow: 0, minWidth: 84, minHeight: 44, borderWidth: 1, borderColor: '#E0E6DF', borderRadius: 8, paddingHorizontal: 12, paddingVertical: 10, backgroundColor: '#FDFEFC', color: '#253A34', fontSize: 14 },
  notesInput: { minHeight: 90, textAlignVertical: 'top' },
  plannerDivider: { height: 1, backgroundColor: '#EDF0E9', marginVertical: 8 },
  historyRow: { paddingVertical: 12, borderBottomWidth: 1, borderBottomColor: '#E7ECE6', gap: 4 },
  warningText: { color: '#A34F21', fontSize: 13, fontWeight: '600' },
  setlistModalRoot: { flex: 1, backgroundColor: '#F7F9F6' },
  setlistModalHeader: { minHeight: 76, paddingHorizontal: 22, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', borderBottomWidth: 1, borderColor: '#E3E9E2', backgroundColor: '#FCFDFB' },
  closeModalButton: { width: 42, height: 42, alignItems: 'center', justifyContent: 'center' },
  setlistModalContent: { width: '100%', maxWidth: 820, alignSelf: 'center', padding: 22, gap: 16 },
  playbackSet: { gap: 8, paddingTop: 14, borderTopWidth: 1, borderColor: '#DDE5DC' },
  playbackSetTitle: { color: '#23745B', fontSize: 18, fontWeight: '700' },
  playbackSong: { flexDirection: 'row', gap: 12, alignItems: 'flex-start', paddingVertical: 9 },
  playbackNotes: { gap: 7, padding: 16, backgroundColor: '#EFF4EC' },
  playbackActions: { gap: 10, paddingTop: 10 },
  breakRow: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 12, borderTopWidth: 1, borderBottomWidth: 1, borderColor: '#EDF0E9' },
  flex: { flex: 1 },
  breakState: { color: '#23745B', fontSize: 12, fontWeight: '600' },
  previewUnavailable: { color: '#77837E', fontSize: 12, lineHeight: 18 },
  previewCard: { backgroundColor: '#FFFFFF', borderWidth: 1, borderColor: '#DFE7DC', borderRadius: 15, padding: 24, gap: 14 },
  previewHeading: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  previewEyebrow: { color: '#8C9B8B', fontSize: 9, fontWeight: '700', letterSpacing: 1.5 },
  previewTitle: { fontSize: 23, lineHeight: 30, letterSpacing: -0.6, fontWeight: '600', color: '#253A34', marginTop: 6 },
  previewEmpty: { color: '#77837E', fontSize: 12, lineHeight: 19, paddingVertical: 6 },
  stageRow: { flexDirection: 'row', alignItems: 'center', gap: 11, borderTopWidth: 1, borderColor: '#EDF0E9', paddingVertical: 12 },
  stageNumber: { width: 28, height: 28, borderRadius: 8, backgroundColor: '#F1F5EF', color: '#23745B', textAlign: 'center', textAlignVertical: 'center', fontSize: 11, fontWeight: '700', overflow: 'hidden' },
  stageLabel: { flex: 1, color: '#253A34', fontSize: 13, fontWeight: '600' },
  stagePending: { color: '#89958B', fontSize: 10 },
  selectedFile: { minHeight: 62, flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 9, paddingHorizontal: 12, borderWidth: 1, borderColor: '#DCE7DC', borderRadius: 10, backgroundColor: '#F8FAF6' },
  selectedFileIcon: { width: 38, height: 38, borderRadius: 9, alignItems: 'center', justifyContent: 'center', backgroundColor: '#E8F1E9' },
  selectedFileDetails: { flex: 1, minWidth: 0, gap: 3 },
  selectedFileEyebrow: { color: '#78847E', fontSize: 10, fontWeight: '700', letterSpacing: 0.7, textTransform: 'uppercase' },
  filename: { color: '#253A34', fontSize: 13, fontWeight: '600' },
  removeSelectedFile: { width: 32, height: 32, borderRadius: 8, alignItems: 'center', justifyContent: 'center', backgroundColor: '#EEF1EC' },
  songCard: { width: '100%', flexDirection: 'column', alignItems: 'stretch', gap: 10, backgroundColor: 'transparent', borderBottomWidth: 1, borderColor: '#E7ECE6', paddingVertical: 14 },
  songInfo: { width: '100%', minWidth: 0, flexGrow: 0, flexShrink: 1, gap: 3 },
  songTitle: { color: '#253A34', fontSize: 16, fontWeight: '700' },
  body: { color: '#59645F', fontSize: 14, lineHeight: 20 },
  meta: { color: '#78847E', fontSize: 12 },
  metadataConfirmed: { color: '#23745B', fontSize: 12, fontWeight: '600' },
  metadataUnconfirmed: { color: '#A33A36', fontSize: 12, fontWeight: '600' },
  songActions: { width: '100%', flexDirection: 'row', alignItems: 'center', justifyContent: 'flex-end', gap: 8 },
  libraryAddButton: { height: 36, minWidth: 90, alignSelf: 'flex-start', alignItems: 'center', justifyContent: 'center', flexShrink: 0, paddingHorizontal: 13, borderRadius: 8, borderWidth: 1, borderColor: '#C8DCCB', backgroundColor: '#F0F5EC' },
  libraryAddButtonDisabled: { borderColor: '#E3E9E2', backgroundColor: '#F7F8F5' },
  libraryAddButtonText: { color: '#1D624D', fontSize: 12, fontWeight: '700' },
  libraryAddButtonTextDisabled: { color: '#89958B' },
  choiceRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 8, alignItems: 'center' },
  choiceChip: { borderWidth: 1, borderColor: '#DDE6DC', backgroundColor: '#FBFCFA', borderRadius: 18, paddingVertical: 8, paddingHorizontal: 12 },
  setChip: { paddingVertical: 5, paddingHorizontal: 9 },
  choiceChipActive: { borderColor: '#23745B', backgroundColor: '#E8F1E9' },
  choiceText: { color: '#59645F', fontSize: 12 },
  choiceTextActive: { color: '#1D624D', fontWeight: '700' },
  plannedSong: { gap: 10, paddingVertical: 14, borderTopWidth: 1, borderColor: '#EDF0E9' },
  orderButton: { minWidth: 32, height: 32, borderWidth: 1, borderColor: '#DFE7DC', borderRadius: 8, alignItems: 'center', justifyContent: 'center' },
  orderButtonDisabled: { opacity: 0.35 },
  orderButtonText: { color: '#23745B', fontSize: 16, fontWeight: '700' },
  removeButtonText: { color: '#A33A36', fontSize: 20, lineHeight: 22 },
  songAction: { width: 36, height: 36, borderRadius: 8, borderWidth: 1, borderColor: '#DFE7DC', alignItems: 'center', justifyContent: 'center', color: '#23745B' },
  confirmBox: { width: '100%', gap: 8, marginTop: 2, padding: 12, borderRadius: 10, borderWidth: 1, borderColor: '#EEE1DD', backgroundColor: '#FBF8F6' },
  confirmMessage: { color: '#59645F', fontSize: 12, lineHeight: 17 },
  confirmActions: { flexDirection: 'row', justifyContent: 'flex-end', alignItems: 'center', gap: 8 },
  confirmCancelButton: { minHeight: 32, justifyContent: 'center', paddingHorizontal: 10, borderRadius: 7 },
  confirmCancelText: { color: '#59645F', fontSize: 12, fontWeight: '600' },
  confirmDeleteButton: { minHeight: 32, justifyContent: 'center', paddingHorizontal: 12, borderRadius: 7, backgroundColor: '#A33A36' },
  confirmDeleteText: { color: '#FFFFFF', fontSize: 12, fontWeight: '700' },
  confirmButtonDisabled: { opacity: 0.5 },
  pagination: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: 8 },
  loading: { flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 14 },
  modalBackdrop: { flex: 1, justifyContent: 'center', padding: 20, backgroundColor: 'rgba(28, 40, 35, 0.42)' },
  metadataModal: { width: '100%', maxWidth: 620, maxHeight: '85%', alignSelf: 'center', gap: 14, padding: 22, borderRadius: 18, backgroundColor: '#FCFDFB', borderWidth: 1, borderColor: '#E7ECE6' },
  metadataModalHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  metadataModalClose: { width: 30, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center', backgroundColor: '#F1F4EF' },
  notFoundSong: { paddingVertical: 10, borderBottomWidth: 1, borderColor: '#E7ECE6' },
  listSectionHeading: { marginTop: 16, borderTopWidth: 1, borderColor: '#E7ECE6', paddingTop: 16 },
});
