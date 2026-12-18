package com.example.mediaportal.repository;

import com.example.mediaportal.entity.Podcast;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PodcastRepository extends JpaRepository<Podcast, Long> {

    @Override
    @EntityGraph(attributePaths = "episodes")
    Optional<Podcast> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "episodes")
    List<Podcast> findAll();
}
