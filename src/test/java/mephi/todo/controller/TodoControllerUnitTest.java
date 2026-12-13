package mephi.todo.controller;

import mephi.todo.dto.CreateTodoDto;
import mephi.todo.dto.PathTodoDto;
import mephi.todo.model.Todo;
import mephi.todo.repository.TodoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TodoControllerUnitTest {

    @Mock
    private TodoRepository repository;

    @InjectMocks
    private TodoController controller;

    @Test
    void getAll_ShouldReturnListOfTodos() {
        List<Todo> todos = List.of(
                new Todo("Task 1", false),
                new Todo("Task 2", true)
        );
        when(repository.findAll()).thenReturn(todos);

        List<Todo> result = controller.getAll();

        assertEquals(2, result.size());
        assertEquals("Task 1", result.get(0).getTitle());
        verify(repository, times(1)).findAll();
    }

    @Test
    void create_WithValidTitle_ShouldSaveAndReturnTodo() {
        CreateTodoDto request = new CreateTodoDto("Buy milk");
        Todo savedTodo = new Todo("Buy milk", false);
        savedTodo.setId(1L);

        when(repository.save(any(Todo.class))).thenReturn(savedTodo);

        Todo result = controller.create(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Buy milk", result.getTitle());
        assertFalse(result.isCompleted());
        verify(repository).save(any(Todo.class));
    }

    @Test
    void create_WithBlankTitle_ShouldThrowBadRequest() {
        CreateTodoDto blankRequest = new CreateTodoDto("   ");
        CreateTodoDto nullRequest = new CreateTodoDto(null);

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class, () -> controller.create(blankRequest));
        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class, () -> controller.create(nullRequest));

        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void update_WhenTodoExists_ShouldUpdateFieldsAndSave() {
        Todo existing = new Todo("Old title", false);
        existing.setId(1L);
        PathTodoDto request = new PathTodoDto(1L, "New title", true);

        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        Todo updated = controller.update(request);

        assertEquals("New title", updated.getTitle());
        assertTrue(updated.isCompleted());
        verify(repository).save(existing);
    }

    @Test
    void update_WhenTodoNotFound_ShouldThrowNotFound() {
        PathTodoDto request = new PathTodoDto(99L, "New title", true);
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.update(request));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void update_WithBlankTitle_ShouldThrowBadRequest() {
        Todo existing = new Todo("Old title", false);
        existing.setId(1L);
        PathTodoDto request = new PathTodoDto(1L, "   ", null);

        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.update(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void delete_WhenTodoExists_ShouldDeleteById() {
        when(repository.existsById(1L)).thenReturn(true);

        controller.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void delete_WhenTodoNotFound_ShouldThrowNotFound() {
        when(repository.existsById(99L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.delete(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(repository, never()).deleteById(any());
    }
}
