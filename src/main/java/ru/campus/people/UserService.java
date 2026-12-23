package ru.campus.people;

import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;

    public record Summary(Long id, String name, String email, Role role) {
    }

    public record Details(Long id, String name, String email, Role role, String bio) {
        static Details of(User user) {
            Profile profile = user.getProfile();
            return new Details(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                    profile == null ? null : profile.getBio());
        }
    }

    public List<Summary> list() {
        return users.findAll(Sort.by("id")).stream()
                .map(u -> new Summary(u.getId(), u.getName(), u.getEmail(), u.getRole())).toList();
    }

    public Details get(Long id) {
        return Details.of(requireUser(id));
    }

    @Transactional
    public Details create(UserRequest input) {
        User user = new User();
        user.setRole(input.role());
        return save(user, input);
    }

    @Transactional
    public Details update(Long id, UserRequest input) {
        User user = requireUser(id);
        if (input.role() != user.getRole()) {
            throw new ResponseStatusException(CONFLICT, "Нельзя изменить роль пользователя");
        }
        return save(user, input);
    }

    @Transactional
    public void delete(Long id) {
        users.delete(requireUser(id));
        users.flush();
    }

    private Details save(User user, UserRequest input) {
        String email = input.email().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).filter(other -> !other.getId().equals(user.getId())).isPresent()) {
            throw new ResponseStatusException(CONFLICT, "Этот email уже используется");
        }
        user.setEmail(email);
        user.setName(input.name().strip());
        if (user.getProfile() == null) {
            user.setProfile(new Profile());
        }
        user.getProfile().setBio(input.bio());
        return Details.of(users.saveAndFlush(user));
    }

    private User requireUser(Long id) {
        return users.findById(id).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Пользователь не найден"));
    }
}
