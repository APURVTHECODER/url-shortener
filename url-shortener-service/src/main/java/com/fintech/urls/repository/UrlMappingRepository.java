package com.fintech.urls.repository;

import com.fintech.urls.entity.UrlMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository //marks this interface as a Spring Data repository, enabling CRUD operations and query derivation for UrlMapping entities
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    /** Indexed lookup on {@code short_code} — B-Tree, O(log N). */
    Optional<UrlMapping> findByShortCode(String shortCode);

    /**
     * Atomic increment to avoid read-modify-write races when multiple redirect
     * requests hit the same code simultaneously.
     */
    @Modifying //marks this method as a modifying query, indicating that it performs an update operation rather than a select
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
    int incrementClickCount(@Param("code") String shortCode);
}
