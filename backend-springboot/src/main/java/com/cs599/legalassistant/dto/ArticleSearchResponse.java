package com.cs599.legalassistant.dto;

import java.util.List;

public record ArticleSearchResponse(
    String query,
    List<ArticleReference> results
) {
}
