package com.cs599.legalassistant.dto;

import java.util.List;

public record SuggestionResponse(
    List<String> suggestions
) {
}
