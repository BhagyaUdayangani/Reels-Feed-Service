package com.highlight.post.service;

import com.highlight.post.dto.ImageDto;

import java.util.List;

public interface HighlightsService {

    void updateThumbnailUrls(List<ImageDto> imageDtoList);

}
