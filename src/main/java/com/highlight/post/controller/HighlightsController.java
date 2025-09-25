package com.highlight.post.controller;

import com.highlight.post.dto.ImageDto;
import com.highlight.post.service.HighlightsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/highlights")
@RequiredArgsConstructor
public class HighlightsController {

    private final HighlightsService highlightsService;

    @PostMapping("/update-thumbnails")
    public ResponseEntity<String> updateThumbnailUrls(@RequestBody List<ImageDto> imageDtoList) {
        log.info("Request received to update thumbnail URLs for {} images", imageDtoList.size());
        highlightsService.updateThumbnailUrls(imageDtoList);
        return ResponseEntity.ok("Thumbnail URLs updated successfully");
    }
}