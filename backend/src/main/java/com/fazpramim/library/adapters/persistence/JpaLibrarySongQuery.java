package com.fazpramim.library.adapters.persistence;

import com.fazpramim.library.application.LibrarySong;
import com.fazpramim.library.application.LibrarySongQuery;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public final class JpaLibrarySongQuery implements LibrarySongQuery {
    private final SongRepository songs;

    public JpaLibrarySongQuery(SongRepository songs) {
        this.songs = songs;
    }

    @Override
    public List<LibrarySong> findOwned(UUID accountId, List<UUID> songIds) {
        if (songIds.isEmpty()) return List.of();
        return songs.findAllBySongIdInAndAccountId(songIds, accountId).stream().map(this::toContract).toList();
    }

    @Override
    public List<LibrarySong> findAllOwned(UUID accountId) {
        return songs.findAllByAccountIdOrderByTitleAscArtistAscSongIdAsc(accountId).stream()
                .map(this::toContract).toList();
    }

    private LibrarySong toContract(SongModel song) {
        return new LibrarySong(song.getSongId(), song.getTitle(), song.getArtist(), song.getAuthor(), song.getGenre(),
                song.getDurationSeconds(), song.getStage());
    }
}
