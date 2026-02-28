package com.simple.systems.todo_service.mapper;

import com.simple.systems.todo_service.dto.TodoDto;
import com.simple.systems.todo_service.entity.TodoEntity;

public final class TodoMapper {

    private TodoMapper() {
    }

    public static TodoDto toDto(TodoEntity entity) {
        if (entity == null) {
            return null;
        }

        return new TodoDto(
                entity.getId(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getDueAt(),
                entity.getCompletedAt()
        );
    }
}

