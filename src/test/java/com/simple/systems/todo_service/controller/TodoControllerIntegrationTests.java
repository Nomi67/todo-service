package com.simple.systems.todo_service.controller;

import tools.jackson.databind.json.JsonMapper;
import com.simple.systems.todo_service.dto.CreateTodoRequest;
import com.simple.systems.todo_service.dto.UpdateTodoDescriptionRequest;
import com.simple.systems.todo_service.dto.UpdateTodoStatusRequest;
import com.simple.systems.todo_service.entity.TodoEntity;
import com.simple.systems.todo_service.entity.enums.TodoStatusEnum;
import com.simple.systems.todo_service.repo.TodoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TodoControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private TodoRepository todoRepository;

    private TodoEntity persistEntity(String description, TodoStatusEnum status,
                                     LocalDateTime dueAt, LocalDateTime completedAt) {
        TodoEntity entity = new TodoEntity();
        entity.setDescription(description);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setDueAt(dueAt);
        entity.setCompletedAt(completedAt);
        entity.setStatus(status);
        return todoRepository.save(entity);
    }

    // ── POST /api/todos ─────────────────────────────────────────────────

    @Test
    @DisplayName("Should create a todo and then retrieve it by id")
    void createAndGetTodo() throws Exception {
        CreateTodoRequest request = new CreateTodoRequest(
                "Write integration tests",
                LocalDateTime.now().plusDays(1)
        );

        String responseBody = mockMvc.perform(post("/api/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.description").value("Write integration tests"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long id = jsonMapper.readTree(responseBody).get("id").asLong();

        mockMvc.perform(get("/api/todos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.description").value("Write integration tests"));
    }

    @Test
    @DisplayName("Should return 400 when creating a todo with blank description")
    void createTodo_blankDescription() throws Exception {
        CreateTodoRequest request = new CreateTodoRequest("", LocalDateTime.now().plusDays(1));

        mockMvc.perform(post("/api/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.description").exists());
    }

    // ── GET /api/todos/{id} ─────────────────────────────────────────────

    @Test
    @DisplayName("Should return 404 when getting a non-existent todo")
    void getTodo_notFound() throws Exception {
        mockMvc.perform(get("/api/todos/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    // ── GET /api/todos ──────────────────────────────────────────────────

    @Test
    @DisplayName("Should list todos with default pagination")
    void listTodos() throws Exception {
        persistEntity("Task A", TodoStatusEnum.NOT_DONE, LocalDateTime.now().plusDays(1), null);
        persistEntity("Task B", TodoStatusEnum.DONE, LocalDateTime.now().plusDays(2), LocalDateTime.now());

        mockMvc.perform(get("/api/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    @DisplayName("Should filter only pending todos when pending=true")
    void listTodos_pendingFilter() throws Exception {
        persistEntity("Pending", TodoStatusEnum.NOT_DONE, LocalDateTime.now().plusDays(1), null);
        persistEntity("Done", TodoStatusEnum.DONE, LocalDateTime.now().plusDays(2), LocalDateTime.now());

        mockMvc.perform(get("/api/todos").param("pending", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description").value("Pending"));
    }

    // ── PATCH /api/todos/{id}/description ────────────────────────────────

    @Test
    @DisplayName("Should update description of an existing todo")
    void updateDescription() throws Exception {
        TodoEntity saved = persistEntity("Old", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);

        UpdateTodoDescriptionRequest request = new UpdateTodoDescriptionRequest("New description");

        mockMvc.perform(patch("/api/todos/{id}/description", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("New description"));
    }

    @Test
    @DisplayName("Should return 404 when updating description of non-existent todo")
    void updateDescription_notFound() throws Exception {
        UpdateTodoDescriptionRequest request = new UpdateTodoDescriptionRequest("Something");

        mockMvc.perform(patch("/api/todos/{id}/description", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Should return 400 when updating description with blank value")
    void updateDescription_blankValidation() throws Exception {
        TodoEntity saved = persistEntity("Existing", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);

        UpdateTodoDescriptionRequest request = new UpdateTodoDescriptionRequest("");

        mockMvc.perform(patch("/api/todos/{id}/description", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    // ── PATCH /api/todos/{id}/status ─────────────────────────────────────

    @Test
    @DisplayName("Should return 404 when updating status of non-existent todo")
    void updateStatus_notFound() throws Exception {
        UpdateTodoStatusRequest request = new UpdateTodoStatusRequest(TodoStatusEnum.DONE);

        mockMvc.perform(patch("/api/todos/{id}/status", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Should return 400 when request body has null status")
    void updateStatus_nullStatus() throws Exception {
        TodoEntity saved = persistEntity("Task", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);

        mockMvc.perform(patch("/api/todos/{id}/status", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": null}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 400 for redundant status transition")
    void updateStatus_redundantTransition() throws Exception {
        TodoEntity saved = persistEntity("Task", TodoStatusEnum.NOT_DONE,
                LocalDateTime.now().plusDays(1), null);

        UpdateTodoStatusRequest request = new UpdateTodoStatusRequest(TodoStatusEnum.NOT_DONE);

        mockMvc.perform(patch("/api/todos/{id}/status", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Todo is already in status NOT_DONE."));
    }

    @Test
    @DisplayName("Should return 400 for malformed request body")
    void malformedRequestBody() throws Exception {
        mockMvc.perform(post("/api/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }
}
