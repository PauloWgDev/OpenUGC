package com.diversestudio.openugc.controller;

import com.diversestudio.openugc.config.ApiPaths;
import com.diversestudio.openugc.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.diversestudio.openugc.dto.StatsDTO;
import com.diversestudio.openugc.service.StatsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = OpenApiConfig.TAG_STATS)
@RequestMapping(ApiPaths.V1 + "/stats")
public class StatsController {
    private final StatsService statsService;

    public StatsController(StatsService statsService)
    {
        this.statsService = statsService;
    }


    // GET /api/v1/stats/{id}
    @GetMapping("/{id}")
    public ResponseEntity<StatsDTO> getStats(@PathVariable("id") Long contentId)
    {
        StatsDTO stats = statsService.getStats(contentId);
        return ResponseEntity.ok(stats);
    }
}
