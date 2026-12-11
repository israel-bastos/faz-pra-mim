package com.fazpramim.library.adapters.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SongRepository extends JpaRepository<SongModel, UUID> {
    Page<SongModel> findAllByAccountId(UUID accountId, Pageable pageable);
    Optional<SongModel> findBySongIdAndAccountId(UUID songId, UUID accountId);
    List<SongModel> findAllBySongIdInAndAccountId(List<UUID> songIds, UUID accountId);
    List<SongModel> findAllByAccountIdOrderByTitleAscArtistAscSongIdAsc(UUID accountId);
    boolean existsByAccountIdAndTitleIgnoreCase(UUID accountId, String title);
    @Query(value = "SELECT COUNT(*) > 0 FROM tb_songs WHERE account_id = :accountId " +
            "AND lower(regexp_replace(btrim(title), '[[:space:]]+', ' ', 'g')) = :normalizedTitle", nativeQuery = true)
    boolean existsByNormalizedTitle(@Param("accountId") UUID accountId, @Param("normalizedTitle") String normalizedTitle);
}
