package com.simple.systems.todo_service.dto;

import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;
import jakarta.validation.constraints.NotNull;

public record UpdateTodoStatusRequest(
        @NotNull
        TodoStatusEnum status
) {
}

