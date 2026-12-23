# ORM Campus

[![Проверка сборки](https://github.com/voidblxde/orm-campus/actions/workflows/verify.yml/badge.svg)](https://github.com/voidblxde/orm-campus/actions/workflows/verify.yml)

Учебная платформа на Java 21, Spring Boot 3.5, Spring Data JPA, Hibernate и PostgreSQL 16. Студент выбирает курс, видит расписание, сдаёт работы и проходит тесты в браузере. Преподаватель управляет программой и проверяет решения через Swagger UI.

[Каталог](docs/catalog.png) · [Результаты студента](docs/results.png) · [ER-диаграмма и решения по ORM](docs/decisions/001-persistence.md) · [Отчёт о проверке](docs/verification.md)

## Запуск за три шага

Потребуется Docker с Compose v2 и доступ в интернет для первой сборки. Устанавливать Java, Maven, Node.js или PostgreSQL на хост не нужно.

```sh
git clone https://github.com/voidblxde/orm-campus.git
cd orm-campus
```

1. В терминале откройте корень клонированного репозитория. Создайте **новый** `.env` с локальным паролем. Если файл уже есть, используйте его: смена переменной не изменит пароль в существующем томе БД.

   PowerShell:
   ```powershell
   if (!(Test-Path .env)) { "DB_PASSWORD=$([guid]::NewGuid().ToString('N'))" | Set-Content .env -Encoding ascii }
   ```
   Linux/macOS с OpenSSL:
   ```sh
   test -f .env || echo "DB_PASSWORD=$(openssl rand -hex 24)" > .env
   ```
2. Выполните `docker compose up -d --build`. Проверьте запуск: `docker compose logs -f app`. После `Started CampusApplication` дождитесь наполнения базы. Ctrl+C завершает просмотр лога, не приложение.
3. Откройте [кабинет](http://127.0.0.1:8080/), [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) или [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs). Если порт занят, добавьте `APP_PORT=18081` отдельной строкой в `.env`, повторите шаг 2 и замените порт в ссылках.

`docker compose down` останавливает стенд и сохраняет данные. PostgreSQL доступна только внутри сети Compose. **Авторизации нет**: идентификатор участника передаётся клиентом. Проверка ролей и принадлежности к курсу не подтверждает личность. Не размещайте стенд в открытой сети, не используйте персональные данные.

## Что проверить в демо

В профиле `dev` на пустой базе создаются преподаватель Мария Орлова, студенты Анна и Иван, два курса, три модуля, пять уроков, три задания и викторина. Даты отсчитываются от первого старта. Повторный запуск не сдвигает дедлайны и не добавляет дубликатов.

1. Выберите Анну → «Основы Hibernate» → «Записаться на курс». В расписании появятся четыре занятия.
2. Из расписания откройте «Сущности и ключи», введите решение задания «Модель книги» и отправьте. Повторную сдачу API отклонит с `409`.
3. В Swagger выполните `GET /api/assignments/1/submissions`. Скопируйте `id` решения Анны (`studentId: 2` на свежей базе). В `PATCH /api/submissions/{id}/grade` отправьте `{"teacherId":1,"score":10,"feedback":"Верно"}`. Откройте «Результаты» в кабинете.
4. В первом модуле нажмите «Начать викторину», ответьте на оба вопроса. Правильные варианты: `@Id` и «Отсоединяет объекты». Ожидается 2 из 2. Повторная попытка создаёт новую запись.
5. Переключитесь на Ивана. У него уже есть запись, работа с оценкой 9 из 10 и пройденный тест. Отписка убирает занятия из расписания, но не удаляет оценки.

## REST API

Префикс `/api`. Нажмите **Try it out** в Swagger, заполните параметры и нажмите **Execute**. Для каждого ресурса `users`, `categories`, `tags`, `courses`, `modules`, `lessons`, `assignments`, `quizzes` доступны `GET` и `POST` коллекции, `GET`, `PUT`, `DELETE` по `/{id}`. Для удаления задания или теста передайте `?teacherId=ID`. Тела запросов, ограничения и примеры — в описаниях модулей:

| Пакет | Назначение и дополнительные операции |
| --- | --- |
| [people](docs/people.md) | Пользователи, роли, профиль, категории, теги |
| [catalog](docs/catalog.md) | Преподаватель и программа курса, модули, материалы и время занятий |
| [learning](docs/learning.md) | `POST/DELETE /courses/{id}/enroll?user=ID`, `GET /courses/{id}/students`, `GET /users/{id}/courses`, `GET/POST /courses/{id}/reviews` |
| [learning — работы](docs/learning.md) | `POST /assignments/{id}/submit`, `GET /assignments/{id}/submissions`, `GET /users/{id}/submissions`, `PATCH /submissions/{id}/grade` |
| [quiz](docs/quiz.md) | `POST /quizzes/{id}/submit`, `GET /quizzes/{id}/results`, `GET /users/{id}/quiz-results` |

Время передаётся в ISO 8601 с часовым поясом, например `2027-09-10T15:00:00Z`. Клиент показывает местное время. Успех: `200`, при создании `201`, при удалении `204`. Ошибки содержат `message`: `400` — ввод, `403` — роль или запись, `404` — объект не найден, `409` — конфликт данных.

## Устройство приложения

`src/main/java/ru/campus` разделён по предметным областям. В каждой — контроллеры с DTO, транзакционные сервисы, JPA-сущности и Spring Data репозитории. `ApiErrors` преобразует ошибки в HTTP-ответы, `DemoData` заполняет пустую БД в одной транзакции. В `src/main/resources/static` — клиент на HTML, CSS и JavaScript без отдельной сборки. `src/test` содержит JUnit 5, MockMvc и профиль H2. Подробности каскадов, ограничений и ленивой загрузки — в [ADR 001](docs/decisions/001-persistence.md).

## Запуск без Docker

Установите JDK 21, Maven 3.9 и PostgreSQL 16. Создайте отдельную БД `campus` с владельцем `campus` (например, `createuser -P campus`, затем `createdb -O campus campus` от администратора PostgreSQL). В PowerShell:

```powershell
$env:DB_URL='jdbc:postgresql://localhost:5432/campus'
$env:DB_USER='campus'
$env:DB_PASSWORD=(Get-Credential -UserName campus -Message 'Пароль PostgreSQL').GetNetworkCredential().Password
mvn spring-boot:run
```

Maven загружает зависимости из `pom.xml`. Файл `.env` читает Compose, а не Maven. Для локального запуска порт задаётся через `PORT` (8080), наполнение — `DEMO_DATA` (true), вывод запросов — `SHOW_SQL` (false), управление схемой — `DDL_AUTO` (update). Профиль по умолчанию — `dev`; `test` доступен только при тестировании. Hibernate создаёт таблицы, но не саму базу.

## Тестирование и CI

```sh
mvn clean verify
mvn -Dtest=DemoTest test
mvn -B -ntp org.apache.maven.plugins:maven-checkstyle-plugin:3.6.0:check "-Dcheckstyle.config.location=checks.xml"
```

Для тестов нужны JDK и Maven, внешняя БД не нужна. Отчёты Surefire — в `target/surefire-reports`. При push и pull request [GitHub Actions](.github/workflows/verify.yml) запускает тесты, Checkstyle, сборку контейнера, проверку программы курса на PostgreSQL и сохраняет JAR как артефакт. Развёртывание на публичном сервере не настроено.
