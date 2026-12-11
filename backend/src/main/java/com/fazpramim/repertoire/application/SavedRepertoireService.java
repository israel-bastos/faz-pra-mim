package com.fazpramim.repertoire.application;

import com.fazpramim.library.application.LibrarySong;
import com.fazpramim.library.application.LibrarySongQuery;
import com.fazpramim.repertoire.adapters.persistence.*;
import com.fazpramim.repertoire.adapters.web.RepertoireUpdateRecordDto;
import com.fazpramim.common.domain.DomainErrorCode;
import com.fazpramim.common.domain.DomainValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class SavedRepertoireService {
    private final SavedRepertoireRepository saved;
    private final RepertoireSnapshotRepository occurrences;
    private final LibrarySongQuery librarySongs;

    public SavedRepertoireService(SavedRepertoireRepository saved, RepertoireSnapshotRepository occurrences, LibrarySongQuery librarySongs) {
        this.saved = saved; this.occurrences = occurrences; this.librarySongs = librarySongs;
    }

    @Transactional(readOnly = true)
    public List<SavedRepertoireModel> list(UUID accountId) { return saved.findAllByAccountIdOrderByCreatedAtDesc(accountId); }

    @Transactional(readOnly = true)
    public SavedRepertoireModel get(UUID accountId, UUID id) { return find(accountId, id); }

    @Transactional
    public SavedRepertoireModel create(UUID accountId, String title, RepertoireSnapshotModel draft) {
        validateTitle(title);
        SavedRepertoireModel current = new SavedRepertoireModel();
        current.setAccountId(accountId); current.setTitle(title.trim()); current.setCreatedAt(draft.getCreatedAt());
        current.setDurationMinutes(draft.getDurationMinutes()); current.setSetCount(draft.getSetCount()); current.setGenre(draft.getGenre());
        current.setNotes(draft.getNotes()); current.setIntention(draft.getIntention()); current.setSongs(draft.getSongs());
        current = saved.save(current);
        draft.setTitle(title.trim()); draft.setSourceRepertoireId(current.getRepertoireId());
        occurrences.save(draft);
        return current;
    }

    @Transactional
    public SavedRepertoireModel update(UUID accountId, UUID id, RepertoireUpdateRecordDto input) {
        validateTitle(input.title());
        SavedRepertoireModel current = find(accountId, id);
        List<UUID> ids = input.songs().stream().map(RepertoireUpdateRecordDto.SongRecordDto::songId).toList();
        if (ids.stream().distinct().count() != ids.size()) throw new IllegalArgumentException("REPEATED_SONG_IN_REPERTOIRE");
        Map<UUID, LibrarySong> owned = new HashMap<>();
        librarySongs.findOwned(accountId, ids).forEach(song -> owned.put(song.songId(), song));
        Map<UUID, RepertoireSnapshotModel.SongSnapshot> previous = new HashMap<>();
        current.getSongs().forEach(song -> previous.put(song.getSongId(), song));
        List<RepertoireSnapshotModel.SongSnapshot> replacedSlots = current.getSongs().stream()
                .filter(song -> !ids.contains(song.getSongId())).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        List<RepertoireSnapshotModel.SongSnapshot> changed = new ArrayList<>();
        int previousSet = 0;
        for (var requested : input.songs()) {
            if (requested.setNumber() < previousSet) throw new DomainValidationException(DomainErrorCode.INVALID_REPERTOIRE_EDIT);
            previousSet = requested.setNumber();
            RepertoireSnapshotModel.SongSnapshot old = previous.get(requested.songId());
            if (old != null) {
                if (!old.getSetNumber().equals(requested.setNumber())) throw new DomainValidationException(DomainErrorCode.INVALID_REPERTOIRE_EDIT);
                changed.add(old);
                continue;
            }
            LibrarySong replacement = owned.get(requested.songId());
            if (replacement == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            RepertoireSnapshotModel.SongSnapshot classification = replacedSlots.stream()
                    .filter(slot -> slot.getSetNumber().equals(requested.setNumber()) && Objects.equals(slot.getStage(), replacement.stage()))
                    .findFirst().orElseThrow(() -> new DomainValidationException(DomainErrorCode.INVALID_REPERTOIRE_EDIT));
            replacedSlots.remove(classification);
            RepertoireSnapshotModel.SongSnapshot row = new RepertoireSnapshotModel.SongSnapshot();
            row.setSongId(replacement.songId()); row.setTitle(replacement.title()); row.setArtist(replacement.artist());
            row.setAuthor(replacement.author()); row.setGenre(replacement.genre()); row.setDurationSeconds(replacement.durationSeconds());
            row.setStage(classification.getStage()); row.setSetNumber(classification.getSetNumber()); changed.add(row);
        }
        if (changed.size() != current.getSongs().size()) throw new DomainValidationException(DomainErrorCode.INVALID_REPERTOIRE_EDIT);
        current.setTitle(input.title().trim()); current.setSongs(changed);
        return saved.save(current);
    }

    @Transactional
    public void delete(UUID accountId, UUID id) { saved.delete(find(accountId, id)); }

    @Transactional(readOnly = true)
    public List<RepertoireSnapshotModel> occurrences(UUID accountId) { return occurrences.findAllByAccountIdOrderByCreatedAtDesc(accountId); }

    private SavedRepertoireModel find(UUID accountId, UUID id) {
        return saved.findByRepertoireIdAndAccountId(id, accountId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private void validateTitle(String title) {
        if (title == null || title.isBlank() || title.trim().length() > 100) throw new DomainValidationException(DomainErrorCode.INVALID_REPERTOIRE_TITLE);
    }
}
