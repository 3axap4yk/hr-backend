# API сервиса hr-backend

Базовый адрес — `http://localhost:8080`. Запросы с JSON-телом используют `Content-Type: application/json`. Ответы возвращаются в JSON, выгрузка кандидатур — в CSV. Кодировка UTF-8.

Для ручной проверки доступны [примеры HTTP-запросов и ответов](requests/README.md), [спецификация OpenAPI](swagger/openapi.json) и [инструкция запуска Swagger UI](../README.md#swagger-ui).

## Роли и заголовки

Аутентификации нет, роль имитируется заголовками. Только для локального прототипа.

| Заголовок | Значения | Когда обязателен |
|---|---|---|
| `X-Role` | `recruiter` или `company` | всегда (кроме `/health`) |
| `X-Company-Id` | существующий id компании, например `C1` | всегда для роли `company` |

Отсутствующий или некорректный `X-Role` даёт `400`. Для роли `company` отсутствующий или пустой `X-Company-Id` также даёт `400`, а неизвестный ID компании — `404`.

## Единый формат ошибок

```json
{ "error": "Понятное описание причины" }
```

| Код | Когда |
|---|---|
| 400 | некорректные или недостающие данные, пустая причина отказа, неверный заголовок роли |
| 403 | действие недоступно роли или данные чужой компании |
| 404 | объект не найден |
| 409 | недопустимый переход статуса, повторное предложение той же пары, закрытая вакансия, закрытие без вышедшего кандидата |

Ошибочный запрос не изменяет данные.

## Статусы

Вакансия: `open`, `closed`.
Кандидатура: `proposed`, `accepted`, `rejected`, `offer_confirmed`, `started`.

Разрешённые переходы кандидатуры:

| Операция | Из | В | Кто |
|---|---|---|---|
| предложить | нет | `proposed` | recruiter (вакансия `open`) |
| принять | `proposed` | `accepted` | company-владелец |
| отклонить | `proposed` | `rejected` (причина обязательна) | company-владелец |
| подтвердить офер | `accepted` | `offer_confirmed` (создаётся чек-лист) | company-владелец |
| выход на работу | `offer_confirmed` | `started` | recruiter |

`rejected` и `started` конечные. После закрытия вакансии новые предложения и переходы запрещены (409), чек-лист остаётся доступным.

## Эндпоинты

### Health
`GET /health` отвечает 200 `{"status":"ok"}`. Заголовки не нужны.

### 1. Создать вакансию
`POST /api/vacancies`. Роль: company.

```json
{ "title": "Java-разработчик", "specialization": "Java", "minExperienceYears": 3, "salaryBudgetMax": 200000 }
```
Ответ 201:
```json
{ "vacancyId": 3, "companyId": "C1", "title": "Java-разработчик", "specialization": "Java",
  "minExperienceYears": 3, "salaryBudgetMax": 200000, "status": "open" }
```
Проверки: title и specialization не пусты; minExperienceYears целое >= 0; salaryBudgetMax > 0. Иначе 400. Роль recruiter получает 403.

### 2. Список вакансий и карточка
`GET /api/vacancies`. Роли: recruiter (все вакансии), company (только свои). Ответ 200: массив вакансий.

`GET /api/vacancies/{id}`. Ответ 200: вакансия и предложенные кандидатуры.
```json
{ "vacancyId": 1, "companyId": "C1", "title": "Java-разработчик", "specialization": "Java",
  "minExperienceYears": 3, "salaryBudgetMax": 200000, "status": "open",
  "applications": [
    { "applicationId": 1, "status": "proposed",
      "candidate": { "candidateId": 1, "name": "Иван", "specialization": "Java",
                     "experienceYears": 4, "salaryExpectation": 180000 } } ] }
```
Чужая вакансия для company: 403.

### 3. Создать кандидата
`POST /api/candidates`. Роль: recruiter.
```json
{ "name": "Иван", "specialization": "Java", "experienceYears": 4, "salaryExpectation": 180000 }
```
Ответ 201: карточка кандидата с `candidateId`. Проверки: name и specialization не пусты; experienceYears целое >= 0; salaryExpectation > 0.

### 4. Список кандидатов и карточка

`GET /api/candidates`. Рекрутер получает массив карточек с кодом `200`. Для компании маршрут недоступен (`403`).

```json
[
  { "candidateId": 1, "name": "Иван", "specialization": "Java", "experienceYears": 4, "salaryExpectation": 180000 }
]
```

`GET /api/candidates/{id}`. Ответ `200` содержит одну карточку в том же формате. Рекрутер видит любого кандидата. Компания видит только кандидата, которого предложили на одну из её вакансий (`403` при отсутствии доступа). Неизвестный кандидат — `404`.

### 5. Подбор кандидатов
`GET /api/vacancies/{id}/matches`. Роль: recruiter. Вакансия должна быть `open` (иначе 409). Сортировка: балл по убыванию, затем `candidateId` по возрастанию.
```json
{ "vacancyId": 1,
  "matches": [
    { "candidateId": 1, "name": "Иван", "totalScore": 3,
      "criteria": {
        "specialization": { "score": 1, "explanation": "Специализация совпадает: Java и Java" },
        "experience":     { "score": 1, "explanation": "Опыт 4 года, требуется 3 года" },
        "salary":         { "score": 1, "explanation": "Ожидания 180000.00 не превышают бюджет 200000.00" } } },
    { "candidateId": 3, "name": "Олег", "totalScore": 0,
      "criteria": {
        "specialization": { "score": 0, "explanation": "Специализации различаются: QA и Java" },
        "experience":     { "score": 0, "explanation": "Опыт 1 год, требуется 3 года" },
        "salary":         { "score": 0, "explanation": "Ожидания 230000.00 превышают бюджет 200000.00" } } } ] }
```
Специализации сравниваются без учёта регистра и пробелов по краям.

### 6. Предложить кандидата
`POST /api/vacancies/{id}/applications`. Роль: recruiter.
```json
{ "candidateId": 1 }
```
Ответ 201:
```json
{ "applicationId": 1, "vacancyId": 1, "candidateId": 1, "status": "proposed" }
```
Ошибки: 404 (нет вакансии или кандидата), 409 (вакансия закрыта или пара уже предлагалась).

### 7. Принять или отклонить
`POST /api/applications/{id}/accept`. Роль: company-владелец. Ответ 200 `{ "applicationId": 1, "status": "accepted" }`.

`POST /api/applications/{id}/reject`. Роль: company-владелец.
```json
{ "reason": "Не подходит по опыту" }
```
Ответ 200 `{ "applicationId": 1, "status": "rejected" }`. Пустая причина: 400. Статус не `proposed`: 409.

### 8. Подтвердить офер
`POST /api/applications/{id}/confirm-offer`. Роль: company-владелец. Допустимо только из `accepted`. Статус, история и четыре пункта чек-листа сохраняются одной транзакцией. Повторный вызов даёт 409 и ничего не меняет.
Ответ 200 `{ "applicationId": 1, "status": "offer_confirmed" }`.

### 9. Чек-лист релокации
`GET /api/applications/{id}/checklist`. Роль — `recruiter`. Ответ `200` содержит массив пунктов.
```json
[ { "itemId": 1, "applicationId": 1, "itemName": "разрешение на работу", "completed": false },
  { "itemId": 2, "applicationId": 1, "itemName": "виза", "completed": false },
  { "itemId": 3, "applicationId": 1, "itemName": "жильё", "completed": false },
  { "itemId": 4, "applicationId": 1, "itemName": "первичное обустройство", "completed": false } ]
```
`POST /api/applications/{id}/checklist/{itemId}/complete`. Роль: recruiter. Ответ `200` содержит обновлённый пункт с теми же полями и `completed: true`. Повтор не создаёт запись и тоже отвечает 200. Работает и после выхода на работу и закрытия вакансии. Если чек-листа ещё нет: 409.

### 10. Выход на работу
`POST /api/applications/{id}/start`. Роль: recruiter. Допустимо только из `offer_confirmed`, иначе 409. Ответ 200 `{ "applicationId": 1, "status": "started" }`.

### 11. Закрыть вакансию
`POST /api/vacancies/{id}/close`. Роль: recruiter. Нужна хотя бы одна кандидатура `started`, иначе 409. Уже закрытая вакансия: 409. Ответ 200 `{ "vacancyId": 1, "status": "closed" }`.

### 12. История
`GET /api/applications/{id}/history`. recruiter видит любую; company только по своим вакансиям (иначе 403).
```json
[ { "fromStatus": null, "toStatus": "proposed", "changedByRole": "recruiter",
    "reason": null, "changedAt": "2026-12-14T10:15:00Z" },
  { "fromStatus": "proposed", "toStatus": "rejected", "changedByRole": "company",
    "reason": "Не подходит по опыту", "changedAt": "2026-12-14T10:20:00Z" } ]
```

### 13. Сводная аналитика
`GET /api/analytics/summary`. recruiter получает данные по всем вакансиям, company только по своим. Считаются текущие статусы без учёта истории.
```json
{ "vacancies": { "open": 2, "closed": 0 },
  "applications": { "proposed": 1, "accepted": 0, "rejected": 1, "offer_confirmed": 0, "started": 0 } }
```
Статусы без записей возвращаются с нулём.

### Дополнительно (после обязательной части)
- `GET /api/vacancies/{id}/applications.csv` — выгрузка кандидатур и статусов в CSV.
  Ответ `200` возвращает файл `vacancy-{id}-applications.csv` с `Content-Type: text/csv; charset=utf-8` и `Content-Disposition: attachment`. Первая строка содержит названия столбцов, далее идёт одна строка на кандидатуру.

  ```csv
  applicationId,candidateId,candidateName,specialization,experienceYears,salaryExpectation,status
  1,1,Иван,Java,4,180000.00,proposed
  ```

  Роль: recruiter — любую вакансию; company — только свою (иначе 403). Неизвестная вакансия — 404.
- `GET /api/analytics/proposals-by-vacancy` — количество предложений по каждой вакансии.
  Роль: recruiter — все вакансии, company — только свои. Ответ: массив
  `{ "vacancyId": 1, "title": "Java-разработчик", "companyId": "C1", "proposals": 2 }`.
  Вакансии без предложений возвращаются с `proposals: 0`.

## Тестовые данные (после запуска БД)

| Что | id | Значения |
|---|---|---|
| Компании | `C1`, `C2` | «Альфа», «Бета» |
| Вакансия | 1 | C1, Java, опыт от 3, бюджет 200000 |
| Вакансия | 2 | C2, QA, опыт от 2, бюджет 150000 |
| Кандидаты | 1, 2, 3 | Иван (Java, 4, 180000), Анна (Java, 1, 190000), Олег (QA, 1, 230000) |
