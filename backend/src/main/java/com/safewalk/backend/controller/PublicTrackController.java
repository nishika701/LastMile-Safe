package com.safewalk.backend.controller;

import com.safewalk.backend.dto.ApiDtos.WalkSessionResponse;
import com.safewalk.backend.service.WalkSessionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicTrackController {

    private final WalkSessionService walkSessionService;

    public PublicTrackController(WalkSessionService walkSessionService) {
        this.walkSessionService = walkSessionService;
    }

    @GetMapping("/track/{shareToken}")
    public WalkSessionResponse trackWalk(@PathVariable String shareToken) {
        return walkSessionService.trackByShareToken(shareToken);
    }
}
