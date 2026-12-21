# Media Portal CMS

Бэкенд системы управления контентом для мультиформатного медиапортала: статьи, видео и подкасты с эпизодами.
Дополнительное задание выполнено с **Redis**: рейтинг популярного контента на Sorted Sets и кеширование через `@Cacheable`.

## Стек

| Назначение | Технология |
|---|---|
| Язык и фреймворк | Java 21, Spring Boot 3.5 (Spring Web, Spring Data JPA, Validation, Cache) |
| База данных | PostgreSQL 16, Hibernate |
| Миграции | Flyway |
| Кеш и статистика | Redis 7 (Spring Data Redis) |
| Документация API | springdoc-openapi (Swagger UI) |
| Тесты | JUnit 5, Mockito, AssertJ, Spring Boot Test, MockMvc, Testcontainers |
| Запуск | Docker, Docker Compose |

## Требования к окружению

- **Docker Desktop** (или Docker Engine + Compose v2) — единственное, что нужно для запуска.
- Для разработки и запуска тестов дополнительно: **JDK 21** и **Maven 3.9+** (или IntelliJ IDEA со встроенным Maven).
- Свободные порты `8080`, `5432`, `6379`.

## Запуск

Из корня проекта одной командой:

```bash
docker compose up --build -d
```

Compose поднимает три контейнера: `postgres`, `redis` и `app`. Приложение стартует после того, как базы прошли healthcheck.
При первом запуске Flyway создаёт схему в пустой базе. Первая сборка образа занимает несколько минут: Maven скачивает зависимости.

Проверить состояние:

```bash
docker compose ps
docker compose logs app --tail 50
```

## Адреса

| Что | URL |
|---|---|
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| Health check | http://localhost:8080/actuator/health |

## Остановка

```bash
docker compose down        # остановить контейнеры, данные сохраняются
docker compose down -v     # остановить и удалить данные PostgreSQL
```

## Запуск для разработки

Поднять только базы и запустить приложение из IDE (`MediaPortalApplication`) или Maven:

```bash
docker compose up -d postgres redis
mvn spring-boot:run
```

## Тесты

```bash
mvn test
```

Интеграционные тесты сами поднимают PostgreSQL и Redis через Testcontainers, поэтому Docker должен быть запущен.

- **Модульные** (`src/test/java/.../service`, `.../statistics`): бизнес-логика сервисов на моках — успешные операции, отсутствующие объекты, конфликт номеров эпизодов, подсчёт и сортировка просмотров.
- **Интеграционные** (`src/test/java/.../integration`): полный стек через MockMvc на реальных PostgreSQL и Redis — применение миграций на пустой базе, CRUD всех сущностей, HTTP-статусы `200/201/204/400/404/409`, формат ошибок, рейтинг и сброс кеша.

## API

| Метод | Путь | Описание | Успешный статус |
|---|---|---|---|
| GET | `/api/articles` | Список статей | 200 |
| GET | `/api/articles/{id}` | Статья по id (засчитывает просмотр) | 200 |
| POST | `/api/articles` | Создать статью | 201 + `Location` |
| PUT | `/api/articles/{id}` | Обновить статью | 200 |
| DELETE | `/api/articles/{id}` | Удалить статью | 204 |
| GET / POST | `/api/videos` | Список / создание видео | 200 / 201 |
| GET / PUT / DELETE | `/api/videos/{id}` | Видео по id / обновление / удаление | 200 / 200 / 204 |
| GET / POST | `/api/podcasts` | Список / создание подкастов | 200 / 201 |
| GET / PUT / DELETE | `/api/podcasts/{id}` | Подкаст с эпизодами / обновление / удаление вместе с эпизодами | 200 / 200 / 204 |
| GET / POST | `/api/podcasts/{id}/episodes` | Эпизоды подкаста / добавление эпизода | 200 / 201 |
| GET / PUT / DELETE | `/api/podcasts/{id}/episodes/{episodeId}` | Эпизод / обновление / удаление | 200 / 200 / 204 |
| GET | `/api/stats/popular` | Топ-10 материалов по просмотрам за последний час | 200 |

### Модель данных

- **Статья**: `title`, `text`, `author`, `publishedAt` (ISO-8601, например `2026-12-01T10:00:00Z`; если не передать, ставится текущее время).
- **Видео**: `title`, `url`, `durationSeconds`.
- **Подкаст**: `title` и список `episodes`.
- **Эпизод подкаста**: `number` (уникален в пределах подкаста), `title`, `audioUrl`, `durationSeconds`.

Связь подкаст → эпизоды: `@OneToMany` / `@ManyToOne`, при удалении подкаста эпизоды удаляются (`cascade` + `ON DELETE CASCADE`).

### Формат ошибок

Все ошибки возвращаются в едином формате:

```json
{
  "timestamp": "2026-12-20T10:15:30.123Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/articles",
  "violations": [
    { "field": "title", "message": "title must not be blank" }
  ]
}
```

| Статус | Когда |
|---|---|
| 400 | Невалидные поля, некорректный JSON, нечисловой id |
| 404 | Объект не найден или неизвестный URL |
| 405 / 415 | Неподдерживаемый метод / тип содержимого |
| 409 | Эпизод с таким номером уже есть в подкасте |
| 500 | Непредвиденная ошибка сервера |

## Redis

**Рейтинг популярного контента (Sorted Sets).**
Каждый успешный `GET /api/{articles|videos|podcasts}/{id}` увеличивает счётчик в минутном наборе `views:minute:{N}` (`ZINCRBY`, элемент `article:1`, `video:2`, …). У ключа есть TTL, поэтому старые данные удаляются сами.
`GET /api/stats/popular` объединяет наборы за последние 60 минут (`ZUNIONSTORE`) и берёт 10 элементов с наибольшим счётом (`ZREVRANGE … WITHSCORES`). Получается скользящее окно «за последний час». Запросы с ответом `404` не учитываются, удалённый контент убирается из рейтинга.

**Кеширование (`@Cacheable`).**
Получение статьи, видео и подкаста по id кешируется в Redis (`articles::{id}`, `videos::{id}`, `podcasts::{id}`, JSON, TTL 10 минут).
Кеш очищается `@CacheEvict` при обновлении и удалении, а для подкаста — ещё и при любом изменении его эпизодов.

Параметры в `application.yml`:

```yaml
app:
  cache:
    ttl: 10m        # время жизни кеша
  popular:
    window: 60m     # окно рейтинга
    limit: 10       # размер топа
```

## Демонстрационный сценарий

Удобнее всего пройти его в **Postman**: импортировать `postman/media-portal.postman_collection.json` и запустить коллекцию целиком (**Run collection**). Запросы выполняются по порядку, id созданных объектов сохраняются в переменные, в каждом запросе есть проверка статуса.
То же можно сделать в Swagger UI или через `curl` (ниже — для bash / Git Bash).

1. **Запуск.** `docker compose up --build -d`, открыть http://localhost:8080/swagger-ui.html.

2. **Статья: создание, чтение, обновление.**
   ```bash
   curl -i -X POST http://localhost:8080/api/articles -H "Content-Type: application/json" \
     -d '{"title":"Rise of Rome","text":"From a settlement to an empire","author":"Daniil","publishedAt":"2026-12-01T10:00:00Z"}'
   # 201 Created, заголовок Location: /api/articles/1

   curl http://localhost:8080/api/articles/1
   curl -X PUT http://localhost:8080/api/articles/1 -H "Content-Type: application/json" \
     -d '{"title":"Rise and Fall of Rome","text":"Updated text","author":"Daniil"}'
   ```

3. **Видео.**
   ```bash
   curl -X POST http://localhost:8080/api/videos -H "Content-Type: application/json" \
     -d '{"title":"Roman Legions","url":"https://video.example.com/legions","durationSeconds":900}'
   ```

4. **Подкаст с эпизодами.**
   ```bash
   curl -X POST http://localhost:8080/api/podcasts -H "Content-Type: application/json" -d '{"title":"History Talks"}'
   curl -X POST http://localhost:8080/api/podcasts/1/episodes -H "Content-Type: application/json" \
     -d '{"number":1,"title":"Founding of Rome","audioUrl":"https://audio.example.com/1.mp3","durationSeconds":1800}'
   curl -X POST http://localhost:8080/api/podcasts/1/episodes -H "Content-Type: application/json" \
     -d '{"number":2,"title":"The Republic","audioUrl":"https://audio.example.com/2.mp3","durationSeconds":2100}'
   curl http://localhost:8080/api/podcasts/1          # подкаст вместе с двумя эпизодами
   ```

5. **Обработка ошибок.**
   ```bash
   curl -i -X POST http://localhost:8080/api/articles -H "Content-Type: application/json" -d '{"title":""}'   # 400 + violations
   curl -i http://localhost:8080/api/articles/999                                                         # 404
   curl -i -X POST http://localhost:8080/api/podcasts/1/episodes -H "Content-Type: application/json" \
     -d '{"number":1,"title":"Duplicate","audioUrl":"https://audio.example.com/x.mp3","durationSeconds":60}'  # 409
   ```

6. **Популярный контент.** Открыть статью несколько раз, видео — один раз, затем запросить топ:
   ```bash
   curl http://localhost:8080/api/articles/1
   curl http://localhost:8080/api/articles/1
   curl http://localhost:8080/api/videos/1
   curl http://localhost:8080/api/stats/popular
   # [{"type":"ARTICLE","id":1,"title":"Rise and Fall of Rome","views":3}, {"type":"VIDEO",...,"views":1}]
   ```

7. **Кеш в Redis.**
   ```bash
   docker compose exec redis redis-cli keys "*"
   # articles::1, videos::1, views:minute:...
   ```
   После `PUT` или `DELETE` статьи ключ `articles::1` исчезает, следующий `GET` снова читает из PostgreSQL.

8. **Удаление.**
   ```bash
   curl -i -X DELETE http://localhost:8080/api/podcasts/1    # 204, эпизоды удаляются вместе с подкастом
   curl -i http://localhost:8080/api/podcasts/1/episodes     # 404
   ```

9. **Остановка.** `docker compose down -v`.

## Структура проекта

```
src/main/java/com/example/mediaportal
├── config        # Redis-кеш, свойства приложения, Clock
├── controller    # REST-контроллеры
├── dto           # входные и выходные DTO с валидацией
├── entity        # JPA-сущности
├── exception     # исключения и единый обработчик ошибок
├── repository    # Spring Data JPA репозитории
├── service       # бизнес-логика
└── statistics    # рейтинг популярного контента в Redis
src/main/resources
├── application.yml
└── db/migration  # миграции Flyway
src/test/java/com/example/mediaportal
├── service, statistics   # модульные тесты
└── integration           # интеграционные тесты (Testcontainers)
postman/media-portal.postman_collection.json
Dockerfile
docker-compose.yml
```
