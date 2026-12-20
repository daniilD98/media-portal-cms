package com.example.mediaportal.controller;

import com.example.mediaportal.statistics.PopularContentResponse;
import com.example.mediaportal.statistics.PopularContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
@Tag(name = "Statistics", description = "Популярный контент (Redis)")
public class PopularContentController {

    private final PopularContentService popularContentService;

    public PopularContentController(PopularContentService popularContentService) {
        this.popularContentService = popularContentService;
    }

    @GetMapping("/popular")
    @Operation(summary = "Топ материалов по просмотрам за последний час")
    public List<PopularContentResponse> getPopular() {
        return popularContentService.getTop();
    }
}
