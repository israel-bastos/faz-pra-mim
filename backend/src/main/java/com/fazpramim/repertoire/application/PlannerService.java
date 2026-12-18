package com.fazpramim.repertoire.application;

import com.fazpramim.repertoire.adapters.persistence.RepertoireDraftModel;
import com.fazpramim.repertoire.adapters.persistence.RepertoireDraftRepository;
import com.fazpramim.repertoire.adapters.persistence.RepertoireSnapshotModel;
import com.fazpramim.repertoire.adapters.persistence.RepertoireSnapshotRepository;
import com.fazpramim.repertoire.adapters.persistence.SavedRepertoireModel;
import com.fazpramim.repertoire.adapters.persistence.SetConfigurationModel;
import com.fazpramim.repertoire.domain.SetConfiguration;
import com.fazpramim.repertoire.domain.SetConfigurationPolicy;
import com.fazpramim.library.application.LibrarySong;
import com.fazpramim.library.application.LibrarySongQuery;
import com.fazpramim.repertoire.adapters.web.PlannerRecordDto;
import com.fazpramim.repertoire.adapters.web.RepertoireTitleRecordDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PlannerService {
    private final RepertoireDraftRepository drafts;
    private final RepertoireSnapshotRepository snapshots;
    private final LibrarySongQuery songs;
    private final SavedRepertoireService savedRepertoires;

    @org.springframework.beans.factory.annotation.Autowired
    public PlannerService(RepertoireDraftRepository drafts, RepertoireSnapshotRepository snapshots, LibrarySongQuery songs, SavedRepertoireService savedRepertoires) {
        this.drafts = drafts;
        this.snapshots = snapshots;
        this.songs = songs;
        this.savedRepertoires = savedRepertoires;
    }


    @Transactional
    public RepertoireDraftModel getDraft(UUID accountId) {
        return drafts.findByAccountId(accountId).orElseGet(() -> {
            RepertoireDraftModel draft = new RepertoireDraftModel();
            draft.setAccountId(accountId);
            return drafts.save(draft);
        });
    }

    @Transactional
    public RepertoireDraftModel saveDraft(UUID accountId, PlannerRecordDto input) {
        List<SetConfiguration> setConfigurations = input.sets().stream()
                .map(item -> new SetConfiguration(item.setNumber(), item.durationMinutes(), item.targetSongCount())).toList();
        SetConfigurationPolicy.validate(setConfigurations);
        int setCount = setConfigurations.size();
        List<UUID> songIds = input.songs().stream().map(PlannerRecordDto.SongSelectionRecordDto::songId).toList();
        if (songIds.stream().distinct().count() != songIds.size()) throw new IllegalArgumentException("REPEATED_SONG_IN_REPERTOIRE");
        Map<UUID, LibrarySong> accountSongs = findAccountSongs(accountId, songIds);
        for (PlannerRecordDto.SongSelectionRecordDto selection : input.songs()) {
            LibrarySong song = accountSongs.get(selection.songId());
            if (song == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if (!isStageValid(song.stage(), selection.setNumber(), setCount)) {
                throw new IllegalArgumentException("INVALID_SONG_STAGE_FOR_SET");
            }
        }
        RepertoireDraftModel draft = drafts.findByAccountId(accountId).orElseGet(RepertoireDraftModel::new);
        draft.setAccountId(accountId);
        draft.setSets(setConfigurations.stream().map(SetConfigurationModel::from).toList());
        draft.setGenre(input.genre());
        draft.setNotes(input.notes());
        draft.setIntention(input.intention());
        draft.setSongs(input.songs().stream()
                .map(item -> RepertoireDraftModel.SongSelection.of(item.songId(), item.setNumber())).toList());
        return drafts.save(draft);
    }

    @Transactional
    public SavedRepertoireModel createSnapshot(UUID accountId, RepertoireTitleRecordDto title) {
        RepertoireDraftModel draft = drafts.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST));
        if (draft.getSongs().isEmpty()) throw new IllegalArgumentException("EMPTY_REPERTOIRE");
        List<SetConfiguration> setConfigurations = draft.getSets().stream().map(SetConfigurationModel::toDomain).toList();
        SetConfigurationPolicy.validate(setConfigurations);
        int setCount = setConfigurations.size();
        List<UUID> songIds = draft.getSongs().stream().map(RepertoireDraftModel.SongSelection::getSongId).toList();
        Map<UUID, LibrarySong> accountSongs = findAccountSongs(accountId, songIds);
        RepertoireSnapshotModel snapshot = new RepertoireSnapshotModel();
        snapshot.setAccountId(accountId);
        snapshot.setCreatedAt(Instant.now());
        snapshot.setSets(draft.getSets());
        snapshot.setGenre(draft.getGenre());
        snapshot.setNotes(draft.getNotes());
        snapshot.setIntention(draft.getIntention());
        List<RepertoireSnapshotModel.SongSnapshot> entries = new java.util.ArrayList<>();
        for (RepertoireDraftModel.SongSelection selection : draft.getSongs()) {
            LibrarySong song = accountSongs.get(selection.getSongId());
            if (song == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if (!isStageValid(song.stage(), selection.getSetNumber(), setCount)) {
                throw new IllegalArgumentException("INVALID_SONG_STAGE_FOR_SET");
            }
            RepertoireSnapshotModel.SongSnapshot entry = new RepertoireSnapshotModel.SongSnapshot();
            entry.setSongId(song.songId());
            entry.setTitle(song.title());
            entry.setArtist(song.artist());
            entry.setAuthor(song.author());
            entry.setGenre(song.genre());
            entry.setDurationSeconds(song.durationSeconds());
            entry.setStage(song.stage());
            entry.setSetNumber(selection.getSetNumber());
            entries.add(entry);
        }
        snapshot.setSongs(entries);
        return savedRepertoires.create(accountId, title.title(), snapshot);
    }

    @Transactional(readOnly = true)
    public List<RepertoireSnapshotModel> listSnapshots(UUID accountId) {
        return savedRepertoires.occurrences(accountId);
    }

    private Map<UUID, LibrarySong> findAccountSongs(UUID accountId, List<UUID> songIds) {
        Map<UUID, LibrarySong> result = new HashMap<>();
        songs.findOwned(accountId, songIds).forEach(song -> result.put(song.songId(), song));
        return result;
    }

    private boolean isStageValid(Integer stage, Integer setNumber, Integer setCount) {
        if (stage == null || stage < 0 || stage > 4 || setNumber == null || setNumber < 1 || setNumber > setCount) return false;
        if (setCount == 1) return stage == 0 || stage == 1 || stage == 4;
        if (setNumber == 1) return stage == 0 || stage == 1 || stage == 2;
        if (setNumber.equals(setCount)) return stage == 1 || stage == 3 || stage == 4;
        return stage == 1 || stage == 2 || stage == 3;
    }
}
