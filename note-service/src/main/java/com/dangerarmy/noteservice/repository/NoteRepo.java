package com.dangerarmy.noteservice.repository;

import com.dangerarmy.noteservice.model.Note;
import jakarta.annotation.Nonnull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NoteRepo extends JpaRepository<Note, Long> {

    @Cacheable(key = "#id", value = "note", unless="#result == null")
    Optional<Note> findById(@Nonnull Long id);

    @Cacheable(key = "#p1 + '_' + #p0", value = "noteByTitleUserId", unless="#result == null")
    Optional<Note> findByTitleAndUserId(String title, Long userId);

    @Caching(put = {
            @CachePut(key = "#entity.id", value = "note")
    },evict = {
            @CacheEvict(key = "#entity.userId", value = "allNotes")
    })
    @Override
    <S extends Note> S save(@Nonnull S entity);

    @Cacheable(key = "#userid", value = "allNotes", unless="#result == null")
    List<Note> findByUserId(Long userid);
}
