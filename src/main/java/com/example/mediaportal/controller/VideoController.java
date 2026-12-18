package com.example.mediaportal.controller;

import com.example.mediaportal.dto.VideoRequest;
import com.example.mediaportal.dto.VideoResponse;
import com.example.mediaportal.service.VideoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/videos")
@Tag(name = "Videos", description = "Видео")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @GetMapping
    @Operation(summary = "Список видео")
    public List<VideoResponse> getAll() {
        return videoService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Видео по id")
    public VideoResponse getById(@PathVariable Long id) {
        return videoService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Создать видео")
    public ResponseEntity<VideoResponse> create(@Valid @RequestBody VideoRequest request) {
        VideoResponse created = videoService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить видео")
    public VideoResponse update(@PathVariable Long id, @Valid @RequestBody VideoRequest request) {
        return videoService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить видео")
    public void delete(@PathVariable Long id) {
        videoService.delete(id);
    }
}
