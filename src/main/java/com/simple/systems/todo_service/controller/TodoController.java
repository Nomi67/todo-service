package com.simple.systems.todo_service.controller;

import com.simple.systems.todo_service.dto.CreateTodoRequest;
import com.simple.systems.todo_service.dto.TodoDto;
import com.simple.systems.todo_service.dto.UpdateTodoDescriptionRequest;
import com.simple.systems.todo_service.dto.UpdateTodoStatusRequest;
import com.simple.systems.todo_service.service.TodoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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

    @PatchMapping("/{id}/status")
    public TodoDto updateStatus(@PathVariable Long id,
                                @Valid @RequestBody UpdateTodoStatusRequest request) {
        return todoService.updateStatus(id, request.status());
    }

    @PatchMapping("/{id}/description")
    public TodoDto updateDescription(@PathVariable Long id,
                                     @Valid @RequestBody UpdateTodoDescriptionRequest request) {
        return todoService.updateDescription(id, request);
    }

    @GetMapping
    public Page<TodoDto> getTodos(@RequestParam(name = "pending", required = false) Boolean pending,
                                  @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return todoService.getTodos(pending, pageable);
    }

    @GetMapping("/{id}")
    public TodoDto getTodo(@PathVariable Long id) {
        return todoService.getTodo(id);
    }
}
