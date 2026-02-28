package com.simple.systems.todo_service.service;

import com.simple.systems.todo_service.entity.TodoEntity;
import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;
import com.simple.systems.todo_service.repo.TodoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class TodoStatusUpdateService {

    private final TodoRepository todoRepository;

    @Scheduled(fixedDelayString = "60000")
    @Transactional(
            propagation = Propagation.REQUIRED,
            isolation = Isolation.READ_COMMITTED
    )
    public void markPastDueItems() {
        LocalDateTime now = LocalDateTime.now();

        List<TodoEntity> candidates =
                todoRepository.findByStatusAndDueAtBefore(TodoStatusEnum.NOT_DONE, now);

        if (candidates.isEmpty()) {
            return;
        }

        for (TodoEntity entity : candidates) {
            entity.setStatus(TodoStatusEnum.PAST_DUE);
        }

        todoRepository.saveAll(candidates);
    }
}

