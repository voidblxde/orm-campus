package ru.campus.people;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class DirectoryConfig {
    @Bean
    DirectoryService<Category> categoryService(CategoryRepository categories) {
        return new DirectoryService<>(categories, Category::new);
    }

    @Bean
    DirectoryService<Tag> tagService(TagRepository tags) {
        return new DirectoryService<>(tags, Tag::new);
    }
}
