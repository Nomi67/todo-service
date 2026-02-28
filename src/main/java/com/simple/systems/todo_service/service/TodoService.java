package com.simple.systems.todo_service.service;

import com.simple.systems.todo_service.dto.CreateTodoRequest;
import com.simple.systems.todo_service.dto.TodoDto;
import com.simple.systems.todo_service.dto.UpdateTodoDescriptionRequest;
import com.simple.systems.todo_service.entity.TodoEntity;
import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;
import com.simple.systems.todo_service.exception.InvalidStatusTransitionException;
import com.simple.systems.todo_service.exception.TodoNotFoundException;
import com.simple.systems.todo_service.mapper.TodoMapper;
import com.simple.systems.todo_service.repo.TodoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class TodoService {

    private final TodoRepository todoRepository;

    @Transactional(
            propagation = Propagation.REQUIRED,
            isolation = Isolation.READ_COMMITTED
    )
    public TodoDto createTodo(CreateTodoRequest request) {
        var now = LocalDateTime.now();

        TodoEntity entity = new TodoEntity();
        entity.setDescription(request.description());
        entity.setCreatedAt(now);
        entity.setDueAt(request.dueAt());
        entity.setCompletedAt(null);
        entity.setStatus(resolveStatusForNotDone(now, request.dueAt()));

        TodoEntity saved = todoRepository.save(entity);
        return TodoMapper.toDto(saved);
    }

    @Transactional(
            propagation = Propagation.REQUIRED,
            isolation = Isolation.READ_COMMITTED
    )
    public TodoDto updateDescription(Long id, UpdateTodoDescriptionRequest request) {
        TodoEntity entity = findTodo(id);
        entity.setDescription(request.description());

        TodoEntity saved = todoRepository.save(entity);
        return TodoMapper.toDto(saved);
    }

    @Transactional(
            propagation = Propagation.REQUIRED,
            isolation = Isolation.READ_COMMITTED
    )
    public TodoDto updateStatus(Long id, TodoStatusEnum status) {
        return switch (status) {
            case DONE -> changeStatus(id, status, LocalDateTime.now());
            case NOT_DONE -> changeStatus(id, status, null);
            case PAST_DUE ->
                    throw new InvalidStatusTransitionException("Status PAST_DUE is managed by the system and cannot be set manually.");
        };
    }

    @Transactional(readOnly = true)
    public Page<TodoDto> getTodos(Boolean pending, Pageable pageable) {
        Specification<TodoEntity> spec = (root, query, cb) -> cb.conjunction();

        if (Boolean.TRUE.equals(pending)) {
            spec = spec.and((root, query, cb) -> cb.notEqual(root.get("status"), TodoStatusEnum.DONE));
        }

        return todoRepository.findAll(spec, pageable)
                .map(TodoMapper::toDto);
    }

    @Transactional(readOnly = true)
    public TodoDto getTodo(Long id) {
        TodoEntity entity = findTodo(id);
        return TodoMapper.toDto(entity);
    }

    private TodoEntity findTodo(Long id) {
        return todoRepository.findById(id)
                .orElseThrow(() -> new TodoNotFoundException("Todo item with id %d not found".formatted(id)));
    }

    private TodoDto changeStatus(Long id, TodoStatusEnum status, LocalDateTime completedAt) {
        TodoEntity entity = findTodo(id);
        if (entity.getStatus() == status) {
            throw new InvalidStatusTransitionException("Todo is already in status %s.".formatted(status));
        }

        entity.setStatus(status);
        entity.setCompletedAt(completedAt);

        TodoEntity saved = todoRepository.save(entity);
        return TodoMapper.toDto(saved);
    }

    private TodoStatusEnum resolveStatusForNotDone(LocalDateTime now, LocalDateTime dueAt) {
        if (dueAt != null && dueAt.isBefore(now)) {
            return TodoStatusEnum.PAST_DUE;
        }
        return TodoStatusEnum.NOT_DONE;
    }

}
