package com.simple.systems.todo_service.service;

import com.simple.systems.todo_service.entity.TodoEntity;
import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;
import com.simple.systems.todo_service.repo.TodoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TodoStatusUpdateServiceTest {

    @Mock
    private TodoRepository todoRepository;

    @InjectMocks
    private TodoStatusUpdateService todoStatusUpdateService;

    private static TodoEntity buildEntity(Long id, String description, TodoStatusEnum status, LocalDateTime dueAt) {
        TodoEntity entity = new TodoEntity();
        entity.setId(id);
        entity.setDescription(description);
        entity.setStatus(status);
        entity.setCreatedAt(dueAt.minusDays(3));
        entity.setDueAt(dueAt);
        entity.setCompletedAt(null);
        return entity;
    }

    @Test
    @DisplayName("should mark all overdue NOT_DONE items as PAST_DUE")
    void shouldMarkOverdueItems() {
        TodoEntity overdue1 = buildEntity(1L, "Task 1", TodoStatusEnum.NOT_DONE, LocalDateTime.now().minusDays(2));
        TodoEntity overdue2 = buildEntity(2L, "Task 2", TodoStatusEnum.NOT_DONE, LocalDateTime.now().minusHours(1));

        when(todoRepository.findByStatusAndDueAtBefore(eq(TodoStatusEnum.NOT_DONE), any(LocalDateTime.class)))
                .thenReturn(List.of(overdue1, overdue2));

        todoStatusUpdateService.markPastDueItems();

        assertThat(overdue1.getStatus()).isEqualTo(TodoStatusEnum.PAST_DUE);
        assertThat(overdue2.getStatus()).isEqualTo(TodoStatusEnum.PAST_DUE);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TodoEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(todoRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(2);
    }

    @Test
    @DisplayName("should not save when no overdue items found")
    void shouldSkipWhenNoCandidates() {
        when(todoRepository.findByStatusAndDueAtBefore(eq(TodoStatusEnum.NOT_DONE), any(LocalDateTime.class)))
                .thenReturn(List.of());

        todoStatusUpdateService.markPastDueItems();

        verify(todoRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("should only query for NOT_DONE items")
    void shouldOnlyQueryNotDoneItems() {
        when(todoRepository.findByStatusAndDueAtBefore(eq(TodoStatusEnum.NOT_DONE), any(LocalDateTime.class)))
                .thenReturn(List.of());

        todoStatusUpdateService.markPastDueItems();

        verify(todoRepository).findByStatusAndDueAtBefore(eq(TodoStatusEnum.NOT_DONE), any(LocalDateTime.class));
        verify(todoRepository, never()).findByStatusAndDueAtBefore(eq(TodoStatusEnum.DONE), any(LocalDateTime.class));
        verify(todoRepository, never()).findByStatusAndDueAtBefore(eq(TodoStatusEnum.PAST_DUE), any(LocalDateTime.class));
    }
}
