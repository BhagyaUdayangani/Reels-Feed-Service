package com.highlight.post.service.impl;

import com.highlight.post.dto.ImageDto;
import com.highlight.post.entity.Highlights;
import com.highlight.post.repository.ReelsRepository;
import com.highlight.post.service.HighlightsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HighlightsServiceImpl implements HighlightsService {

    private final ReelsRepository highlightsRepository;

    @Transactional
    public void updateThumbnailUrls(List<ImageDto> imageDtoList) {
        int pageSize = 100;
        int pageNumber = 0;
        boolean hasMorePages = true;

        log.info("Starting thumbnail URL update process with batch size: {}", pageSize);

        while (hasMorePages) {
            Pageable pageable = PageRequest.of(pageNumber, pageSize);
            Page<Highlights> highlightsPage = highlightsRepository.findAll(pageable);

            List<Highlights> highlights = highlightsPage.getContent();
            if (highlights.isEmpty()) {
                hasMorePages = false;
                continue;
            }

            log.info("Processing batch {} with {} records", pageNumber, highlights.size());

            // Process the current batch
            for (Highlights highlight : highlights) {
                String currentThumbnailUrl = highlight.getThumbnailUrl();
                if (currentThumbnailUrl != null) {
                    for (ImageDto imageDto : imageDtoList) {
                        if (currentThumbnailUrl.contains(imageDto.getEncryptUrl())) {
                            highlight.setThumbnailUrl(imageDto.getImageUrl());
                            highlight.setUpdatedAt(System.currentTimeMillis());
                            break;
                        }
                    }
                }
            }

            // Save current batch
            highlightsRepository.saveAll(highlights);
            log.info("Saved batch {}", pageNumber);

            pageNumber++;
            hasMorePages = pageNumber < highlightsPage.getTotalPages();
        }

        log.info("Finished updating thumbnail URLs, processed {} batches", pageNumber);
    }

}
