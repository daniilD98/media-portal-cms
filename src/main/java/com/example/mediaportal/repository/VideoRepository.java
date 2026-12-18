package com.example.mediaportal.repository;

import com.example.mediaportal.entity.Video;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoRepository extends JpaRepository<Video, Long> {
}
