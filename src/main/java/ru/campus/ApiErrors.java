package ru.campus;

import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import java.util.stream.Collectors;
import ru.campus.people.Role;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ApiErrors {
    record ErrorBody(String message) {}

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorBody> domain(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(new ErrorBody(error.getReason()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ErrorBody conflict() {
        return new ErrorBody("Запись уже существует или используется в других данных.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody validation(MethodArgumentNotValidException error) {
        return new ErrorBody(error.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .sorted().collect(Collectors.joining("; ")));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody malformed(Exception error) {
        if (error.getCause() instanceof MismatchedInputException input && input.getTargetType() == Role.class) {
            return new ErrorBody("role: укажите STUDENT, TEACHER или ADMIN");
        }
        return new ErrorBody("Проверьте обязательные параметры, типы значений и формат JSON.");
    }
}
