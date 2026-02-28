package com.simple.systems.todo_service.service;

import com.simple.systems.todo_service.dto.CreateTodoRequest;
import com.simple.systems.todo_service.dto.TodoDto;
import com.simple.systems.todo_service.dto.UpdateTodoDescriptionRequest;
import com.simple.systems.todo_service.entity.TodoEntity;
import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;
import com.simple.systems.todo_service.exception.InvalidStatusTransitionException;
import com.simple.systems.todo_service.exception.TodoNotFoundException;
import com.simple.systems.todo_service.repo.TodoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private TodoRepository todoRepository;

    @InjectMocks
    private TodoService todoService;

    private static TodoEntity buildEntity(Long id, String description, TodoStatusEnum status,
                                          LocalDateTime dueAt, LocalDateTime completedAt) {
        TodoEntity entity = new TodoEntity();
        entity.setId(id);
        entity.setDescription(description);
        entity.setStatus(status);
        entity.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        entity.setDueAt(dueAt);
        entity.setCompletedAt(completedAt);
        return entity;
    }

    private void stubSaveWithId(Long id) {
        when(todoRepository.save(any(TodoEntity.class))).thenAnswer(invocation -> {
            TodoEntity saved = invocation.getArgument(0);
            saved.setId(id);
            return saved;
        });
    }

    private void stubSavePassThrough() {
        when(todoRepository.save(any(TodoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ── createTodo ──────────────────────────────────────────────────────

    static Stream<Arguments> createTodo_statusResolution() {
        return Stream.of(
                Arguments.of(LocalDateTime.now().plusDays(3), TodoStatusEnum.NOT_DONE, "future dueAt"),
                Arguments.of(null, TodoStatusEnum.NOT_DONE, "null dueAt"),
                Arguments.of(LocalDateTime.now().minusDays(1), TodoStatusEnum.PAST_DUE, "past dueAt")
        );
    }

    @ParameterizedTest(name = "createTodo: should resolve status to {1} when {2}")
    @MethodSource("createTodo_statusResolution")
    void createTodo_shouldResolveCorrectStatus(LocalDateTime dueAt, TodoStatusEnum expectedStatus, String scenario) {
        CreateTodoRequest request = new CreateTodoRequest("Buy groceries", dueAt);
        stubSaveWithId(1L);

        TodoDto result = todoService.createTodo(request);

        assertThat(result.status()).isEqualTo(expectedStatus);
        assertThat(result.description()).isEqualTo("Buy groceries");
        assertThat(result.dueAt()).isEqualTo(dueAt);
        assertThat(result.completedAt()).isNull();
    }

    // ── updateDescription ───────────────────────────────────────────────

    @Test
    @DisplayName("updateDescription: should update description and return dto")
    void updateDescription_shouldUpdateDescription() {
        TodoEntity existing = buildEntity(1L, "Old desc", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);

        when(todoRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSavePassThrough();

        TodoDto result = todoService.updateDescription(1L, new UpdateTodoDescriptionRequest("New desc"));

        assertThat(result.description()).isEqualTo("New desc");
        assertThat(result.id()).isEqualTo(1L);
        verify(todoRepository).save(existing);
    }

    @Test
    @DisplayName("updateDescription: should throw TodoNotFoundException when id does not exist")
    void updateDescription_shouldThrowWhenNotFound() {
        when(todoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.updateDescription(999L, new UpdateTodoDescriptionRequest("x")))
                .isInstanceOf(TodoNotFoundException.class);
    }

    // ── updateStatus ────────────────────────────────────────────────────

    @Test
    @DisplayName("updateStatus: NOT_DONE -> DONE should set completedAt")
    void updateStatus_shouldMarkDone() {
        TodoEntity existing = buildEntity(1L, "Task", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);

        when(todoRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSavePassThrough();

        TodoDto result = todoService.updateStatus(1L, TodoStatusEnum.DONE);

        assertThat(result.status()).isEqualTo(TodoStatusEnum.DONE);
        assertThat(result.completedAt()).isNotNull();
    }

    @Test
    @DisplayName("updateStatus: DONE -> NOT_DONE should clear completedAt")
    void updateStatus_shouldMarkNotDone() {
        TodoEntity existing = buildEntity(1L, "Task", TodoStatusEnum.DONE,
                LocalDateTime.now().plusDays(1), LocalDateTime.now());

        when(todoRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSavePassThrough();

        TodoDto result = todoService.updateStatus(1L, TodoStatusEnum.NOT_DONE);

        assertThat(result.status()).isEqualTo(TodoStatusEnum.NOT_DONE);
        assertThat(result.completedAt()).isNull();
    }

    @Test
    @DisplayName("updateStatus: should reject setting status to PAST_DUE manually")
    void updateStatus_shouldRejectPastDueStatus() {
        assertThatThrownBy(() -> todoService.updateStatus(1L, TodoStatusEnum.PAST_DUE))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("PAST_DUE");

        verifyNoInteractions(todoRepository);
    }

    @Test
    @DisplayName("updateStatus: should reject no-op transition NOT_DONE -> NOT_DONE")
    void updateStatus_shouldRejectRedundantTransition() {
        TodoEntity existing = buildEntity(1L, "Task", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);

        when(todoRepository.findById(1L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> todoService.updateStatus(1L, TodoStatusEnum.NOT_DONE))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("already");

        verify(todoRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateStatus: should throw TodoNotFoundException when id does not exist")
    void updateStatus_shouldThrowWhenNotFound() {
        when(todoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.updateStatus(999L, TodoStatusEnum.DONE))
                .isInstanceOf(TodoNotFoundException.class)
                .hasMessageContaining("999");
    }

    // ── getTodo ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("getTodo: should return dto when todo exists")
    void getTodo_shouldReturnDto() {
        TodoEntity entity = buildEntity(5L, "Read a book", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(2), null);

        when(todoRepository.findById(5L)).thenReturn(Optional.of(entity));

        TodoDto result = todoService.getTodo(5L);

        assertThat(result.id()).isEqualTo(5L);
        assertThat(result.description()).isEqualTo("Read a book");
        assertThat(result.status()).isEqualTo(TodoStatusEnum.NOT_DONE);
    }

    @Test
    @DisplayName("getTodo: should throw TodoNotFoundException when id does not exist")
    void getTodo_shouldThrowWhenNotFound() {
        when(todoRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.getTodo(404L))
                .isInstanceOf(TodoNotFoundException.class)
                .hasMessageContaining("404");
    }

    // ── getTodos ────────────────────────────────────────────────────────

    static Stream<Arguments> getTodos_pendingFilterCases() {
        return Stream.of(
                Arguments.of(null, "null"),
                Arguments.of(Boolean.FALSE, "false"),
                Arguments.of(Boolean.TRUE, "true")
        );
    }

    @ParameterizedTest(name = "getTodos: should query repository when pending={1}")
    @MethodSource("getTodos_pendingFilterCases")
    @SuppressWarnings("unchecked")
    void getTodos_shouldDelegateToRepository(Boolean pending, String label) {
        Pageable pageable = PageRequest.of(0, 10);
        TodoEntity entity = buildEntity(1L, "Item", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);
        Page<TodoEntity> page = new PageImpl<>(List.of(entity), pageable, 1);

        when(todoRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        Page<TodoDto> result = todoService.getTodos(pending, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().getFirst().description()).isEqualTo("Item");
        verify(todoRepository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    @DisplayName("getTodos: should return empty page when no todos exist")
    @SuppressWarnings("unchecked")
    void getTodos_shouldReturnEmptyPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<TodoEntity> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(todoRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(emptyPage);

        Page<TodoDto> result = todoService.getTodos(null, pageable);

        assertThat(result.getTotalElements()).isZero();
        assertThat(result.getContent()).isEmpty();
    }
}
