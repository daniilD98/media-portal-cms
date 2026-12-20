package com.example.mediaportal.controller;

import com.example.mediaportal.dto.EpisodeRequest;
import com.example.mediaportal.dto.EpisodeResponse;
import com.example.mediaportal.dto.PodcastRequest;
import com.example.mediaportal.dto.PodcastResponse;
import com.example.mediaportal.service.PodcastService;
import com.example.mediaportal.statistics.ContentType;
import com.example.mediaportal.statistics.PopularContentService;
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
@RequestMapping("/api/podcasts")
@Tag(name = "Podcasts", description = "Подкасты и их эпизоды")
public class PodcastController {

    private final PodcastService podcastService;
    private final PopularContentService popularContentService;

    public PodcastController(PodcastService podcastService, PopularContentService popularContentService) {
        this.podcastService = podcastService;
        this.popularContentService = popularContentService;
    }

    @GetMapping
    @Operation(summary = "Список подкастов с эпизодами")
    public List<PodcastResponse> getAll() {
        return podcastService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Подкаст по id с эпизодами")
    public PodcastResponse getById(@PathVariable Long id) {
        PodcastResponse response = podcastService.findById(id);
        popularContentService.recordView(ContentType.PODCAST, id);
        return response;
    }

    @PostMapping
    @Operation(summary = "Создать подкаст")
    public ResponseEntity<PodcastResponse> create(@Valid @RequestBody PodcastRequest request) {
        PodcastResponse created = podcastService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить подкаст")
    public PodcastResponse update(@PathVariable Long id, @Valid @RequestBody PodcastRequest request) {
        return podcastService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить подкаст вместе с эпизодами")
    public void delete(@PathVariable Long id) {
        podcastService.delete(id);
    }

    @GetMapping("/{podcastId}/episodes")
    @Operation(summary = "Эпизоды подкаста")
    public List<EpisodeResponse> getEpisodes(@PathVariable Long podcastId) {
        return podcastService.findEpisodes(podcastId);
    }

    @GetMapping("/{podcastId}/episodes/{episodeId}")
    @Operation(summary = "Эпизод по id")
    public EpisodeResponse getEpisode(@PathVariable Long podcastId, @PathVariable Long episodeId) {
        return podcastService.findEpisode(podcastId, episodeId);
    }

    @PostMapping("/{podcastId}/episodes")
    @Operation(summary = "Добавить эпизод в подкаст")
    public ResponseEntity<EpisodeResponse> addEpisode(@PathVariable Long podcastId,
                                                      @Valid @RequestBody EpisodeRequest request) {
        EpisodeResponse created = podcastService.addEpisode(podcastId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{podcastId}/episodes/{episodeId}")
    @Operation(summary = "Обновить эпизод")
    public EpisodeResponse updateEpisode(@PathVariable Long podcastId, @PathVariable Long episodeId,
                                         @Valid @RequestBody EpisodeRequest request) {
        return podcastService.updateEpisode(podcastId, episodeId, request);
    }

    @DeleteMapping("/{podcastId}/episodes/{episodeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить эпизод")
    public void deleteEpisode(@PathVariable Long podcastId, @PathVariable Long episodeId) {
        podcastService.deleteEpisode(podcastId, episodeId);
    }
}
