package com.simple.systems.todo_service.dto;

import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;

import java.time.LocalDateTime;

public record TodoDto(Long id, String description, TodoStatusEnum status, LocalDateTime createdAt, LocalDateTime dueAt,
                      LocalDateTime completedAt) {
}
