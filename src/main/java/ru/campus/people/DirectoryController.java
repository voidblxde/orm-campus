package ru.campus.people;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
public abstract class DirectoryController {
    private final DirectoryService<?> service;

    public record NameRequest(@NotBlank @Size(max = 100) String name) {
    }

    @GetMapping
    public List<DirectoryService.Entry> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public DirectoryService.Entry get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DirectoryService.Entry create(@Valid @RequestBody NameRequest input) {
        return service.create(input.name());
    }

    @PutMapping("/{id}")
    public DirectoryService.Entry update(@PathVariable Long id, @Valid @RequestBody NameRequest input) {
        return service.update(id, input.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
