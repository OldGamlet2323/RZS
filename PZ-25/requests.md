# MovieLib: складні запити, пагінація і повнотекстовий пошук (ПЗ 2.5)

Надбудова над ПЗ 2.3: `Movie` тепер має зв'язок `@ManyToOne Director`, є повнотекстовий пошук (`tsvector` + GIN + тригер), пагінований ендпоінт `/page` із власним `PageDto`, фільтр за жанром і тести репозиторію на `@DataJpaTest` + Testcontainers.

## Запуск

Потрібні JDK 21 і Docker. Команди виконуються в теці `PZ-25`.

```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

Застосунок: `http://localhost:8086`, база: `localhost:5436`. Схему, сід, `director`, `search_vector`, GIN-індекс і тригер створює Liquibase (`ddl-auto: validate`).

```bash
./mvnw test        # JDK 21; Testcontainers піднімає власний postgres:16-alpine
```

## Ендпоінти

| Метод | URL | Опис |
|---|---|---|
| GET | `/api/movies/page?page=&size=&sort=&genre=` | сторінка карток (`PageDto`), фільтр за жанром |
| GET | `/api/movies/search?q=` | повнотекстовий пошук, сортування за `ts_rank` |
| GET | `/api/movies/top-rated`, `/count?director=` | VIEW і збережена функція з ПЗ 2.3 |
| GET/POST/PUT/DELETE | `/api/movies[/{id}]` | CRUD (`director` у запиті — ім'я; відсутній режисер створюється) |

`PageDto`: `content`, `page`, `size`, `totalElements`, `totalPages`.

## Дві сторінки переліку

```bash
curl 'http://localhost:8086/api/movies/page?page=0&size=3&sort=year,asc'
```

```json
{
  "content": [
    {"id": 2, "title": "The Godfather", "director": "Francis Ford Coppola", "year": 1972, "genre": "Crime", "posterUrl": "/posters/godfather.jpg"},
    {"id": 5, "title": "Pulp Fiction", "director": "Quentin Tarantino", "year": 1994, "genre": "Crime", "posterUrl": "/posters/pulp-fiction.jpg"},
    {"id": 3, "title": "Spirited Away", "director": "Hayao Miyazaki", "year": 2001, "genre": "Animation", "posterUrl": "/posters/spirited-away.jpg"}
  ],
  "page": 0, "size": 3, "totalElements": 6, "totalPages": 2
}
```

```bash
curl 'http://localhost:8086/api/movies/page?page=1&size=3&sort=year,asc'
```

```json
{
  "content": [
    {"id": 1, "title": "Inception", "director": "Christopher Nolan", "year": 2010, "genre": "Sci-Fi", "posterUrl": "/posters/inception.jpg"},
    {"id": 6, "title": "The Grand Budapest Hotel", "director": "Wes Anderson", "year": 2014, "genre": "Comedy", "posterUrl": "/posters/grand-budapest-hotel.jpg"},
    {"id": 4, "title": "Interstellar", "director": "Christopher Nolan", "year": 2014, "genre": "Sci-Fi", "posterUrl": "/posters/interstellar.jpg"}
  ],
  "page": 1, "size": 3, "totalElements": 6, "totalPages": 2
}
```

Сортування за спаданням: `?sort=rating,desc`. Невідоме поле (`?sort=budget`) дає `400` з повідомленням `Невідоме поле сортування 'budget'`.

## Фільтр за жанром

```bash
curl 'http://localhost:8086/api/movies/page?genre=crime&page=0&size=5&sort=rating,desc'
```

```json
{
  "content": [
    {"id": 2, "title": "The Godfather", "director": "Francis Ford Coppola", "year": 1972, "genre": "Crime", "posterUrl": "/posters/godfather.jpg"},
    {"id": 5, "title": "Pulp Fiction", "director": "Quentin Tarantino", "year": 1994, "genre": "Crime", "posterUrl": "/posters/pulp-fiction.jpg"}
  ],
  "page": 0, "size": 5, "totalElements": 2, "totalPages": 1
}
```

## Повнотекстовий пошук

Міграція `008-add-fulltext-search.yaml`: стовпець `search_vector tsvector`, початкове заповнення, GIN-індекс і тригер `BEFORE INSERT OR UPDATE`. Вектор будується з конфігурацією `simple`; назва має вагу `A`, жанр і режисер — `B`, тож збіг у назві ранжується вище.

Пошук за словом, а не підрядком:

```bash
curl 'http://localhost:8086/api/movies/search?q=inception'    # знаходить Inception
curl 'http://localhost:8086/api/movies/search?q=incep'        # []
```

Кілька слів звужують результат (логічне «І»):

```bash
curl 'http://localhost:8086/api/movies/search?q=nolan%20sci-fi'
```

```json
[
  {"id": 1, "title": "Inception", "director": "Christopher Nolan", "year": 2010, "genre": "Sci-Fi", "posterUrl": "/posters/inception.jpg"},
  {"id": 4, "title": "Interstellar", "director": "Christopher Nolan", "year": 2014, "genre": "Sci-Fi", "posterUrl": "/posters/interstellar.jpg"}
]
```

Нативний запит повертає лише впорядковані `id`, а сутності разом із режисером довантажуються одним `JOIN FETCH`-запитом і ставляться в порядок релевантності:

```sql
SELECT id FROM movie
WHERE search_vector @@ plainto_tsquery('simple', :q)
ORDER BY ts_rank(search_vector, plainto_tsquery('simple', :q)) DESC, id
```

## N+1: до і після

Тест `MovieRepositoryDataJpaTest.lazyDirector_causesNPlusOne_entityGraphRemovesIt` рахує SQL-запити через `Statistics` Hibernate. Лог SQL (`spring.jpa.show-sql`) для 5 фільмів.

Без графа: 1 + 5 запитів.

```
select m1_0.id,m1_0.director_id,m1_0.genre,... from movie m1_0 where m1_0.genre='NPlusOneGenre'
select d1_0.id,d1_0.name from director d1_0 where d1_0.id=?
select d1_0.id,d1_0.name from director d1_0 where d1_0.id=?
select d1_0.id,d1_0.name from director d1_0 where d1_0.id=?
select d1_0.id,d1_0.name from director d1_0 where d1_0.id=?
select d1_0.id,d1_0.name from director d1_0 where d1_0.id=?
```

З `@EntityGraph(attributePaths = {"director"})` на `findAll(Pageable)`, `findById` і `findByGenreIgnoreCase`: один запит із `JOIN`.

```
select m1_0.id,m1_0.director_id,d1_0.id,d1_0.name,m1_0.genre,... from movie m1_0
  join director d1_0 on d1_0.id=m1_0.director_id where upper(m1_0.genre)=upper(?) fetch first ? rows only
```

## Тести репозиторію

`MovieRepositoryDataJpaTest` (`@DataJpaTest` + `@AutoConfigureTestDatabase(replace = NONE)` + Testcontainers) перевіряє:

- розмір сторінки і метадані (25 записів, `size=10` → 10/10/5, `totalPages=3`);
- сортування за спаданням і фільтр за жанром без урахування регістру;
- пошук за словом, а не підрядком, і звуження кількома словами;
- що тригер перераховує `search_vector` після `UPDATE`;
- що збіг у назві ранжується вище за збіг у режисері (самостійна, тест релевантності);
- N+1 і його усунення через `@EntityGraph`.

Кожен тест створює власні дані з унікальними словами й жанром, а транзакція відкочується після тесту, тож порядок запуску не має значення.

## CRUD

```bash
curl -i -X POST http://localhost:8086/api/movies \
  -H 'Content-Type: application/json' \
  -d '{"title":"Dune","director":"Denis Villeneuve","year":2021,"genre":"Sci-Fi","rating":8.0}'
curl -i http://localhost:8086/api/movies/7
curl -i -X DELETE http://localhost:8086/api/movies/7
```

Очікувані статуси: `201`, `200`, `204`.
