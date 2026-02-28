package com.simple.systems.todo_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateTodoDescriptionRequest(
        @NotBlank
        @Size(max = 500)
        String description
) {
}

