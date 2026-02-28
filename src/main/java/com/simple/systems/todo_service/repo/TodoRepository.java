package com.simple.systems.todo_service.repo;

import com.simple.systems.todo_service.entity.TodoEntity;
import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;

public interface TodoRepository extends JpaRepository<TodoEntity, Long>, JpaSpecificationExecutor<TodoEntity> {

    List<TodoEntity> findByStatusAndDueAtBefore(TodoStatusEnum status, LocalDateTime dueBefore);
}
