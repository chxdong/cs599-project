package com.cs599.legalassistant.model;

public record LegalArticle(
    String title,
    String content,
    String lawName,
    String article,
    String sourceFile,
    String searchText
) {
}
