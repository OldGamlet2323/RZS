# MovieLib на PostgreSQL (ПЗ 2.3)

CRUD сутності `Movie` на PostgreSQL: Liquibase, Spring Data JPA, пагінація, сортування, фільтр, VIEW і збережена функція.

## Запуск

Потрібні JDK 21+ та Docker. Команди виконуються в теці `PZ-2-3`.

```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

Застосунок: `http://localhost:8085`, база: `localhost:5433`. Таблицю, 6 стартових фільмів, подання та функцію створює Liquibase.

Тести (піднімають власний PostgreSQL через Testcontainers):

```bash
./mvnw test
```

Повернутися до чистої бази: `docker compose down -v`.

## Пагінація і сортування

| Параметр | Значення | За замовчуванням |
|---|---|---|
| `page` | номер сторінки, з 0 | `0` |
| `size` | розмір сторінки, не більше 100 | `20` |
| `sort` | `поле,asc` або `поле,desc`, можна повторювати | `id` |
| `genre` | фільтр за жанром без урахування регістру | — |

### Сторінка 0

```bash
curl 'http://localhost:8085/api/movies?page=0&size=3&sort=year,asc'
```

```json
{
  "content": [
    {"id": 2, "title": "The Godfather", "year": 1972, "genre": "Crime", "posterUrl": "/posters/godfather.jpg"},
    {"id": 5, "title": "Pulp Fiction", "year": 1994, "genre": "Crime", "posterUrl": "/posters/pulp-fiction.jpg"},
    {"id": 3, "title": "Spirited Away", "year": 2001, "genre": "Animation", "posterUrl": "/posters/spirited-away.jpg"}
  ],
  "page": {"size": 3, "number": 0, "totalElements": 6, "totalPages": 2}
}
```

### Сторінка 1

```bash
curl 'http://localhost:8085/api/movies?page=1&size=3&sort=year,asc'
```

```json
{
  "content": [
    {"id": 1, "title": "Inception", "year": 2010, "genre": "Sci-Fi", "posterUrl": "/posters/inception.jpg"},
    {"id": 4, "title": "Interstellar", "year": 2014, "genre": "Sci-Fi", "posterUrl": "/posters/interstellar.jpg"},
    {"id": 6, "title": "The Grand Budapest Hotel", "year": 2014, "genre": "Comedy", "posterUrl": "/posters/grand-budapest-hotel.jpg"}
  ],
  "page": {"size": 3, "number": 1, "totalElements": 6, "totalPages": 2}
}
```

### Фільтр за жанром

```bash
curl 'http://localhost:8085/api/movies?genre=crime&page=0&size=5&sort=rating,desc'
```

```json
{
  "content": [
    {"id": 2, "title": "The Godfather", "year": 1972, "genre": "Crime", "posterUrl": "/posters/godfather.jpg"},
    {"id": 5, "title": "Pulp Fiction", "year": 1994, "genre": "Crime", "posterUrl": "/posters/pulp-fiction.jpg"}
  ],
  "page": {"size": 5, "number": 0, "totalElements": 2, "totalPages": 1}
}
```

### Невідоме поле сортування

```bash
curl -i 'http://localhost:8085/api/movies?sort=budget'
```

`400 Bad Request`:

```json
{"status": 400, "error": "Bad Request", "message": "Невідоме поле сортування 'budget'", "details": []}
```

## VIEW `top_rated_movie`

Фільми з рейтингом від 8.7.

```bash
curl http://localhost:8085/api/movies/top-rated
```

```json
[
  {"id": 2, "title": "The Godfather", "year": 1972, "genre": "Crime", "posterUrl": "/posters/godfather.jpg"},
  {"id": 5, "title": "Pulp Fiction", "year": 1994, "genre": "Crime", "posterUrl": "/posters/pulp-fiction.jpg"},
  {"id": 1, "title": "Inception", "year": 2010, "genre": "Sci-Fi", "posterUrl": "/posters/inception.jpg"},
  {"id": 4, "title": "Interstellar", "year": 2014, "genre": "Sci-Fi", "posterUrl": "/posters/interstellar.jpg"}
]
```

## Збережена функція `count_movies_by_director`

```bash
curl 'http://localhost:8085/api/movies/count?director=Christopher%20Nolan'
```

```json
2
```

## CRUD

```bash
curl -i http://localhost:8085/api/movies/1

curl -i -X POST http://localhost:8085/api/movies \
  -H 'Content-Type: application/json' \
  -d '{"title":"Dune","director":"Denis Villeneuve","year":2021,"genre":"Sci-Fi","rating":8.0}'

curl -i -X PUT http://localhost:8085/api/movies/7 \
  -H 'Content-Type: application/json' \
  -d '{"title":"Dune: Part One","director":"Denis Villeneuve","year":2021,"genre":"Sci-Fi","rating":8.1}'

curl -i -X DELETE http://localhost:8085/api/movies/7
```

Очікувані статуси: `200`, `201`, `200`, `204`. Приклад з `id=7` розрахований на чисту базу.
