package ru.campus.people;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategoryController extends DirectoryController {
    public CategoryController(DirectoryService<Category> service) {
        super(service);
    }
}
