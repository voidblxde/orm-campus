package ru.campus;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.catalog.Course;
import ru.campus.catalog.CourseModule;
import ru.campus.catalog.Lesson;
import ru.campus.learning.Assignment;
import ru.campus.learning.Enrollment;
import ru.campus.learning.Submission;
import ru.campus.people.*;
import ru.campus.quiz.*;

@Component
@ConditionalOnProperty(name = "campus.demo", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
class DemoData implements ApplicationRunner {
    private final EntityManager db;
    private final UserRepository users;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0 || db.createQuery("select count(c) from Category c", Long.class)
                .getSingleResult() > 0 || db.createQuery("select count(t) from Tag t", Long.class).getSingleResult() > 0) {
            return;
        }
        User teacher = user("Мария Орлова", "maria", Role.TEACHER);
        user("Анна Волкова", "anna", Role.STUDENT);
        User ivan = user("Иван Соколов", "ivan", Role.STUDENT);
        Category category = new Category();
        category.setName("Базы данных");
        db.persist(category);
        Course course = course(teacher, category, "Основы Hibernate",
                "От первой сущности до загрузки графа объектов без лишних SQL-запросов.", "Hibernate");
        CourseModule first = module(course, 1, "От таблицы к объекту");
        Lesson intro = lesson(first, 1, "Сущности и ключи",
                "@Entity отмечает класс, которым управляет JPA. Поле @Id отличает одну строку от другой. "
                + "Для ключа, который выдаёт база при вставке, используйте @GeneratedValue(strategy = GenerationType.IDENTITY).");
        lesson(first, 3, "Контекст персистентности",
                "Внутри одного контекста два вызова find с одинаковым ключом вернут один объект. "
                + "После clear объект станет отсоединённым. Сравните результаты через == до и после clear.");
        CourseModule second = module(course, 2, "Связи и загрузка");
        Lesson lazy = lesson(second, 5, "Ленивая загрузка",
                "Коллекция LAZY инициализируется при чтении в открытой сессии. "
                + "Соберите DTO внутри транзакции или загрузите нужную связь через left join fetch.");
        lesson(second, 7, "Проблема N + 1",
                "Один запрос списка и отдельный запрос для каждой коллекции дают N + 1. "
                + "Включите SQL-лог и сравните число запросов с пакетной загрузкой и без неё.");
        Assignment task = assignment(intro, 4, "Модель книги", "Опишите класс Book с генерируемым ключом и обязательным названием.");
        assignment(lazy, 9, "Граф курса", "Напишите JPQL-запрос, который вернёт курс с модулями, включая пустой курс.");
        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudent(ivan);
        db.persist(enrollment);
        Submission solution = new Submission();
        solution.setAssignment(task);
        solution.setStudent(ivan);
        solution.setContent("@Entity class Book { @Id @GeneratedValue Long id; @Column(nullable=false) String title; }");
        solution.setScore(9);
        solution.setFeedback("Верно. Для переносимости добавьте явный protected-конструктор без параметров.");
        db.persist(solution);
        quiz(first, ivan);

        Course sql = course(teacher, category, "SQL для Java-разработчиков",
                "Научитесь читать запросы Hibernate и проверять их в PostgreSQL.", "SQL");
        Lesson joins = lesson(module(sql, 1, "Связанные таблицы"), 2, "INNER JOIN и LEFT JOIN",
                "INNER JOIN оставляет только совпавшие пары. LEFT JOIN сохраняет также строки слева без пары, "
                + "подставляя NULL для полей правой таблицы.");
        assignment(joins, 6, "Список студентов", "Выведите всех студентов, в том числе не записанных ни на один курс.");
    }

    private User user(String name, String login, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(login + "@example.org");
        user.setRole(role);
        user.setProfile(new Profile());
        db.persist(user);
        return user;
    }

    private Course course(User teacher, Category category, String title, String description, String label) {
        Tag tag = new Tag();
        tag.setName(label);
        db.persist(tag);
        Course course = new Course();
        course.setTeacher(teacher);
        course.setCategory(category);
        course.setTitle(title);
        course.setDescription(description);
        course.getTags().add(tag);
        db.persist(course);
        return course;
    }

    private CourseModule module(Course course, int index, String title) {
        CourseModule module = new CourseModule();
        module.setCourse(course);
        module.setOrderIndex(index);
        module.setTitle(title);
        db.persist(module);
        return module;
    }

    private Lesson lesson(CourseModule module, int day, String title, String content) {
        Lesson lesson = new Lesson();
        lesson.setModule(module);
        lesson.setTitle(title);
        lesson.setContent(content);
        lesson.setStartsAt(Instant.now().truncatedTo(ChronoUnit.DAYS).plus(day, ChronoUnit.DAYS).plus(15, ChronoUnit.HOURS));
        db.persist(lesson);
        return lesson;
    }

    private Assignment assignment(Lesson lesson, int day, String title, String description) {
        Assignment task = new Assignment();
        task.setLesson(lesson);
        task.setTitle(title);
        task.setDescription(description);
        task.setDueDate(Instant.now().plus(day, ChronoUnit.DAYS));
        task.setMaxScore(10);
        db.persist(task);
        return task;
    }

    private void quiz(CourseModule module, User student) {
        Quiz quiz = new Quiz();
        quiz.setTitle("Сущности и контекст JPA");
        quiz.setModule(module);
        question(quiz, "Какая аннотация указывает первичный ключ?", "@Column", "@Id", 1);
        question(quiz, "Что делает EntityManager.clear()?", "Отсоединяет объекты", "Удаляет строки из БД", 0);
        db.persist(quiz);
        QuizSubmission result = new QuizSubmission();
        result.setStudent(student);
        result.setQuiz(quiz);
        result.setScore(2);
        result.setTotal(2);
        result.setTakenAt(Instant.now());
        db.persist(result);
        log.info("Создан учебный тест курса Hibernate: id={}", quiz.getId());
    }

    private void question(Quiz quiz, String text, String first, String second, int correct) {
        Question question = new Question();
        question.setText(text);
        question.setQuiz(quiz);
        quiz.getQuestions().add(question);
        for (int i = 0; i < 2; i++) {
            AnswerOption option = new AnswerOption();
            option.setQuestion(question);
            option.setText(i == 0 ? first : second);
            option.setCorrect(i == correct);
            question.getOptions().add(option);
        }
    }
}
