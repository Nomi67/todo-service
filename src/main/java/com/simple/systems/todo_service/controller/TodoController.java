package com.simple.systems.todo_service.controller;

import com.simple.systems.todo_service.dto.CreateTodoRequest;
import com.simple.systems.todo_service.dto.TodoDto;
import com.simple.systems.todo_service.service.TodoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/todos")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TodoDto create(@Valid @RequestBody CreateTodoRequest request) {
        return todoService.createTodo(request);
    }

    @GetMapping("/{id}")
    public TodoDto getTodo(@PathVariable Long id) {
        return todoService.getTodo(id);
    }
}
