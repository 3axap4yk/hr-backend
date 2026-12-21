# HR Backend (Bridge360 Hackathon)

Бэкенд-сервис сопровождения найма: рекрутер ведёт кандидатов и предлагает их на вакансии, компания-клиент принимает решения. Сервис проводит кандидатуру по этапам от предложения до выхода на работу, ведёт историю решений, создаёт чек-лист релокации и закрывает вакансию.

Учебная модель на синтетических данных. Полноценной авторизации нет: роль и компания передаются HTTP-заголовками. Пользовательского интерфейса нет, работа идёт через HTTP (curl, Postman).

## Технологии

- Java 17, Maven
- HTTP-сервер: `com.sun.net.httpserver` (встроен в JDK), собственный роутер
- PostgreSQL 16 в Docker, доступ через чистый JDBC
- Jackson (JSON), JUnit 5 (тесты)
- Комплексные серверные фреймворки (Spring, Quarkus, Micronaut и т.п.) не используются

## Что нужно установить

- Java 17 или новее (`java -version`)
- Maven (`mvn -version`)
- Docker с плагином compose (`docker compose version`)
- Для скриптов проверки: bash, curl, python3

## Быстрый старт

```bash
# 1. База данных (при первом старте создаёт таблицы и тестовые данные)
docker compose up -d
docker compose ps                    # дождитесь статуса healthy

# 2. Сборка
mvn clean package -DskipTests

# 3. Запуск
java -jar target/hr-backend-1.0-SNAPSHOT.jar

# 4. Проверка
curl http://localhost:8080/health
```

Приложение слушает порт 8080. Запустить можно и класс `Main` из IDE.

Параметры подключения к БД (значения по умолчанию подходят для `docker-compose.yml`):

| Переменная | По умолчанию |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/bridge360` |
| `DB_USER` | `bridge360` |
| `DB_PASSWORD` | `bridge360` |

Остановка и сброс данных:

```bash
docker compose down        # остановить, данные сохраняются
docker compose down -v     # остановить и удалить данные
docker compose up -d       # после -v база создаётся заново вместе с тестовыми данными
```

Скрипты из `db/init/` выполняются только при создании пустой базы, поэтому после их изменения нужен `down -v`.


## Схема БД

**6 таблиц** (`db/init/V1__init.sql`): `companies`, `vacancies`, `candidates`, `applications`, `application_history`, `relocation_checklist_items`.

Ключевые ограничения: `UNIQUE(vacancy_id, candidate_id)` на `applications` (защита от дубля пары), `UNIQUE(application_id, item_name)` на чек-листе (защита от дублей пунктов), `CHECK` на статусы вакансий и кандидатур, `CHECK` на обязательную причину при `rejected`. Связи: `vacancies → companies`, `applications → vacancies, candidates`, `application_history` и `relocation_checklist_items → applications` (каскадное удаление).

## Транзакции и защита от гонок

- **Атомарность:** `Transaction.run()` — `rollback` при любой ошибке. Подтверждение офера (статус + 4 пункта чек-листа + история) — одной транзакцией.
- **Гонка `close ↔ propose/transition`:** `SELECT ... FOR UPDATE` на вакансии + условный `UPDATE ... WHERE status = ?` (0 строк → 409) + `UNIQUE(vacancy_id, candidate_id)` на БД.
- **Ошибки БД → HTTP-коды** (`Transaction.translate`): `23505` → 409, `22001` → 400, остальное → 500.

## Данные

- Хранятся в Docker volume `pgdata` — переживают перезапуск приложения и контейнера.
- Сиды `C1`, `C2`, `V1`, `V2`, `K1`, `K2`, `K3` грузятся автоматически из `db/init/V2__seed.sql`.
- Сброс: `docker compose down -v && docker compose up -d`. Проверка сохранности: `bash scripts/e2e.sh` → `docker compose restart postgres` → `bash scripts/e2e.sh --after-restart`.


## Swagger UI

[Спецификация OpenAPI 3.0.3](docs/swagger/openapi.json) описывает все 20 операций. Для просмотра нужен только Docker Compose. Выполните из корня проекта следующую команду.

```bash
docker compose -f docs/swagger/compose.yaml up -d
```

Откройте [Swagger UI](http://127.0.0.1:8081/). Чтобы отправлять запросы, запустите приложение на хосте на порту 8080 и PostgreSQL по инструкции выше. Оставьте первый сервер в списке **Servers**. Контейнер передаёт запросы к приложению через `host.docker.internal`.

1. Откройте `GET /health`, нажмите **Try it out**, затем **Execute**. Ожидается ответ `200` с телом `{"status":"ok"}`.
2. В `GET /api/vacancies` выберите `X-Role` со значением `recruiter` для просмотра всех вакансий. Для роли `company` заполните `X-Company-Id`, например `C1`.
3. Учитывайте, что запросы POST изменяют подключённую БД. Для работы с кандидатурой используйте `applicationId` из ответа на предложение кандидата.

Если Swagger UI открывается, но запрос возвращает 502, проверьте доступность приложения на порту 8080. Остановить только документацию можно отдельной командой.

```bash
docker compose -f docs/swagger/compose.yaml down
```

## Роли и заголовки

| Заголовок | Значения |
|---|---|
| `X-Role` | `recruiter` или `company` (обязателен) |
| `X-Company-Id` | id существующей компании, например `C1` (обязателен для `company`) |

Рекрутер видит данные всех компаний. Компания видит только свои вакансии, предложенных ей кандидатов и историю по своим вакансиям.

## API

Полное описание с примерами запросов и ответов: [docs/api.md](docs/api.md).

| Метод и путь | Кто | Назначение |
|---|---|---|
| `GET /health` | все | проверка работы сервиса |
| `POST /api/vacancies` | company | создать вакансию |
| `GET /api/vacancies` | оба | список вакансий |
| `GET /api/vacancies/{id}` | оба | карточка вакансии с предложенными кандидатурами |
| `POST /api/vacancies/{id}/close` | recruiter | закрыть вакансию |
| `GET /api/vacancies/{id}/matches` | recruiter | подбор кандидатов с баллами и пояснениями |
| `POST /api/vacancies/{id}/applications` | recruiter | предложить кандидата |
| `GET /api/vacancies/{id}/applications.csv` | оба | выгрузка кандидатур в CSV |
| `POST /api/candidates` | recruiter | создать кандидата |
| `GET /api/candidates` | recruiter | список кандидатов |
| `GET /api/candidates/{id}` | оба | карточка кандидата |
| `POST /api/applications/{id}/accept` | company | принять предложение |
| `POST /api/applications/{id}/reject` | company | отклонить (нужна причина) |
| `POST /api/applications/{id}/confirm-offer` | company | подтвердить офер, создаётся чек-лист |
| `POST /api/applications/{id}/start` | recruiter | зафиксировать выход на работу |
| `GET /api/applications/{id}/history` | оба | история переходов |
| `GET /api/applications/{id}/checklist` | recruiter | чек-лист релокации |
| `POST /api/applications/{id}/checklist/{itemId}/complete` | recruiter | отметить пункт выполненным |
| `GET /api/analytics/summary` | оба | сводка по вакансиям и кандидатурам |
| `GET /api/analytics/proposals-by-vacancy` | оба | количество предложений по вакансиям |

Коды ответов: 200/201 успех, 400 некорректные данные, 403 нет прав, 404 не найдено, 409 конфликт статуса или дубль. Тело ошибки: `{"error": "описание"}`. Ошибочный запрос ничего не меняет в данных.

## Правила переходов

| Операция | Из | В | Кто |
|---|---|---|---|
| предложить | нет | `proposed` | recruiter, вакансия `open`, пара ещё не предлагалась |
| принять | `proposed` | `accepted` | company-владелец |
| отклонить | `proposed` | `rejected` (причина обязательна) | company-владелец |
| подтвердить офер | `accepted` | `offer_confirmed` (создаётся чек-лист из 4 пунктов) | company-владелец |
| выход на работу | `offer_confirmed` | `started` | recruiter |
| закрыть вакансию | `open` | `closed` | recruiter, есть кандидатура `started` |

`rejected` и `started` конечные. После закрытия вакансии новые предложения и смена статусов запрещены, чек-лист остаётся доступным.

## Подбор кандидатов

Три критерия по 1 баллу: специализация совпадает (без учёта регистра и пробелов), опыт не меньше требуемого, зарплатные ожидания не выше бюджета. Итог от 0 до 3, сортировка по убыванию балла, затем по `candidateId`. Для каждого критерия возвращается пояснение. Результат рекомендательный.

## Тестовые данные

Загружаются автоматически (`db/init/V2__seed.sql`).

| Что | id | Значения |
|---|---|---|
| Компания | `C1` | «Альфа» |
| Компания | `C2` | «Бета» |
| Вакансия | 1 | C1, Java, опыт от 3, бюджет 200000, `open` |
| Вакансия | 2 | C2, QA, опыт от 2, бюджет 150000, `open` |
| Кандидат | 1 | Иван, Java, 4 года, 180000 |
| Кандидат | 2 | Анна, Java, 1 год, 190000 |
| Кандидат | 3 | Олег, QA, 1 год, 230000 |

Ожидаемый подбор: для вакансии 1 порядок 1, 2, 3 (баллы 3, 2, 0); для вакансии 2 порядок 1, 3, 2 (баллы 1, 1, 0).

## Тестирование

```bash
mvn clean test                       # модульные тесты, БД не нужна
```

Интеграционные тесты и скрипты требуют **свежей БД** и запущенного приложения:

```bash
docker compose down -v
docker compose up -d                 # дождаться healthy
java -jar target/hr-backend-1.0-SNAPSHOT.jar      # в отдельном окне

mvn test -Dtest='*IT'                # интеграционные тесты
```

Сквозная проверка всех сценариев ТЗ с контролем состояния БД (также на свежей БД):

```bash
bash scripts/e2e.sh                  # основной прогон
# перезапустить БД и приложение
docker compose restart postgres
bash scripts/e2e.sh --after-restart  # проверка сохранности данных
```

Быстрая проверка вакансий: `bash scripts/vacancies.sh`.

## Архитектура

Слоистое приложение, пакет `hr.backend`:

| Слой | Назначение |
|---|---|
| `api` | контроллеры, роутер, чтение заголовков роли, формат ошибок, JSON |
| `service` | бизнес-логика: права, проверки, оркестрация операций |
| `domain` | модели, статусы, правила подбора и переходов, валидация, исключения |
| `repository` | SQL-запросы к PostgreSQL |
| `config` | подключение к БД и помощник транзакций |

Ключевые решения:

- Правила переходов и подбор вынесены в чистые классы домена (`TransitionRules`, `CandidateMatcher`), их проверяют модульные тесты.
- Смена статуса, запись истории и создание чек-листа выполняются одной транзакцией (`Transaction.run`). При ошибке откатывается всё.
- Статус меняется условным `UPDATE ... WHERE status = ?`, это защищает от гонки двух одновременных запросов (0 изменённых строк даёт 409).
- Нарушение уникальности (повторное предложение той же пары) превращается в 409.
- Все ошибки обрабатывает один `ErrorHandler`, наружу уходит единый формат.

## Модель данных

Шесть таблиц (`db/init/V1__init.sql`): `companies`, `vacancies`, `candidates`, `applications`, `application_history`, `relocation_checklist_items`.

- `applications`: уникальная пара `(vacancy_id, candidate_id)`, `CHECK` на допустимые статусы.
- `application_history`: исходный и новый статус, роль, причина отказа, время; причина обязательна при `rejected`.
- `relocation_checklist_items`: уникальная пара `(application_id, item_name)`, поэтому дубли пунктов невозможны.
- Индексы на внешние ключи и статусы.
- Данные хранятся в томе Docker и переживают перезапуск приложения и контейнера.

## Структура репозитория

```
hr-backend/
├── README.md
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── db/init/              скрипты БД (схема и тестовые данные)
├── docs/                 описание API
├── scripts/              скрипты проверки (vacancies.sh, e2e.sh)
└── src/
    ├── main/java/hr/backend/    api, service, domain, repository, config
    └── test/java/hr/backend/    модульные и интеграционные тесты
```

## Частые проблемы

- **500 и `Connection refused` в логе приложения, тесты падают массово:** не запущена БД. Проверьте `docker compose ps` и `docker compose logs postgres`.
- **Контейнер БД сразу завершается с `Permission denied` на `/docker-entrypoint-initdb.d`:** `chmod -R a+rX db/init`, затем `docker compose down -v` и `docker compose up -d`.
- **Порт 5432 или 8080 занят:** остановите другой процесс или смените порт.
- **Скрипт или тесты ругаются на несвежую БД:** `docker compose down -v` и `docker compose up -d`.
- **PowerShell 5.1:** команды выполняйте по очереди, `&&` не поддерживается; вместо `curl` используйте `curl.exe`.

## Ограничения

- Аутентификация имитируется заголовками, это допустимо только для локального прототипа.
- Нет пагинации, фильтрации и поиска (по условиям задания).
- Интеграционные тесты используют общую БД, запускаются на свежей базе.
- Суммы выражены в условных единицах в месяц, конвертации валют нет.
- Схема БД применяется только при создании пустой базы, миграций с версионированием нет.
