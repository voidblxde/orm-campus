package ru.campus.people;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService service;

    @GetMapping
    public List<UserService.Summary> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public UserService.Details get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserService.Details create(@Valid @RequestBody UserRequest input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    public UserService.Details update(@PathVariable Long id, @Valid @RequestBody UserRequest input) {
        return service.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
