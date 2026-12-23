package ru.campus.people;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tags")
public class TagController extends DirectoryController {
    public TagController(DirectoryService<Tag> service) {
        super(service);
    }
}
