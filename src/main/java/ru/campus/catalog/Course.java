package ru.campus.catalog;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ru.campus.people.Category;
import ru.campus.people.Tag;
import ru.campus.people.User;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "courses")
@Getter
@Setter
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 4000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Category category;

    @ManyToMany
    @JoinTable(name = "course_tags", joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    @OrderBy("id")
    private Set<Tag> tags = new LinkedHashSet<>();

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex, id")
    private List<CourseModule> modules = new ArrayList<>();
}
