package com.example.mediaportal.controller;

import com.example.mediaportal.dto.ArticleRequest;
import com.example.mediaportal.dto.ArticleResponse;
import com.example.mediaportal.service.ArticleService;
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
@RequestMapping("/api/articles")
@Tag(name = "Articles", description = "Статьи")
public class ArticleController {

    private final ArticleService articleService;
    private final PopularContentService popularContentService;

    public ArticleController(ArticleService articleService, PopularContentService popularContentService) {
        this.articleService = articleService;
        this.popularContentService = popularContentService;
    }

    @GetMapping
    @Operation(summary = "Список статей")
    public List<ArticleResponse> getAll() {
        return articleService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Статья по id")
    public ArticleResponse getById(@PathVariable Long id) {
        ArticleResponse response = articleService.findById(id);
        popularContentService.recordView(ContentType.ARTICLE, id);
        return response;
    }

    @PostMapping
    @Operation(summary = "Создать статью")
    public ResponseEntity<ArticleResponse> create(@Valid @RequestBody ArticleRequest request) {
        ArticleResponse created = articleService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить статью")
    public ArticleResponse update(@PathVariable Long id, @Valid @RequestBody ArticleRequest request) {
        return articleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить статью")
    public void delete(@PathVariable Long id) {
        articleService.delete(id);
    }
}
