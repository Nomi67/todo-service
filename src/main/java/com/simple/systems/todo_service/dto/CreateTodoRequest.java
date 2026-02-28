package com.simple.systems.todo_service.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateTodoRequest(
        @NotBlank
        @Size(max = 500)
        String description,
        @FutureOrPresent
        LocalDateTime dueAt
) {
}


