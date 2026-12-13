package mephi.todo;

import mephi.todo.dto.CreateTodoDto;
import mephi.todo.dto.PathTodoDto;
import mephi.todo.model.Todo;
import mephi.todo.repository.TodoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Testcontainers
class TodoE2ETest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private RestTestClient restClient;

    @Autowired
    private TodoRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void fullTodoLifecycle_CreateGetUpdateDelete() {
        // 1. Создаём задачу (POST /api/todos)
        Todo created = restClient.post()
                .uri("/api/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateTodoDto("Изучить Testcontainers"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Todo.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(created);
        assertNotNull(created.getId());
        assertEquals("Изучить Testcontainers", created.getTitle());
        assertFalse(created.isCompleted());

        // 2. Получаем список всех задач (GET /api/todos)
        List<Todo> allTodos = restClient.get()
                .uri("/api/todos")
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<Todo>>() {})
                .returnResult()
                .getResponseBody();

        assertNotNull(allTodos);
        assertEquals(1, allTodos.size());
        assertEquals(created.getId(), allTodos.get(0).getId());

        // 3. Обновляем задачу (PATCH /api/todos/update)
        Todo updated = restClient.patch()
                .uri("/api/todos/update")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new PathTodoDto(created.getId(), "Написать E2E тесты", true))
                .exchange()
                .expectStatus().isOk()
                .expectBody(Todo.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(updated);
        assertEquals("Написать E2E тесты", updated.getTitle());
        assertTrue(updated.isCompleted());

        // Проверяем, что изменения реально дошли до PostgreSQL
        Todo fromDb = repository.findById(created.getId()).orElseThrow();
        assertEquals("Написать E2E тесты", fromDb.getTitle());
        assertTrue(fromDb.isCompleted());

        // 4. Удаляем задачу (DELETE /api/todos/{id})
        restClient.delete()
                .uri("/api/todos/{id}", created.getId())
                .exchange()
                .expectStatus().isNoContent();

        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void validationAndErrorCases_ShouldReturnProperHttpStatuses() {
        // Создание с пустым title -> 400 Bad Request
        restClient.post()
                .uri("/api/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateTodoDto("   "))
                .exchange()
                .expectStatus().isBadRequest();

        // Обновление несуществующего ID -> 404 Not Found
        restClient.patch()
                .uri("/api/todos/update")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new PathTodoDto(9999L, "Test", true))
                .exchange()
                .expectStatus().isNotFound();

        // Удаление несуществующего ID -> 404 Not Found
        restClient.delete()
                .uri("/api/todos/{id}", 9999L)
                .exchange()
                .expectStatus().isNotFound();
    }
}
