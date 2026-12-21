# Кандидатуры

Используйте фактический `applicationId` из ответа на предложение. В примерах кандидатура `1` проходит до выхода на работу, а кандидатура `2` используется для отказа. Порядок проверок описан в [оглавлении](README.md#порядок-сквозной-проверки).

## `POST /api/vacancies/{id}/applications` — предложить кандидата

Роль — `recruiter`. Вакансия `open`.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/applications \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{"candidateId":1}'
```

**Ответ `201`**

```json
{
  "applicationId": 1,
  "vacancyId": 1,
  "candidateId": 1,
  "status": "proposed"
}
```

### Ошибки

#### 409 — повторное предложение той же пары

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/applications \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{"candidateId":1}'
```

**Ответ `409`**

```json
{
  "error": "Кандидат уже предложен на эту вакансию"
}
```

#### 404 — неизвестный кандидат

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/applications \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{"candidateId":999}'
```

**Ответ `404`**

```json
{
  "error": "Кандидат не найден: 999"
}
```

#### 400 — не указан candidateId

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/applications \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{}'
```

**Ответ `400`**

```json
{
  "error": "Не указан candidateId"
}
```

## `POST /api/applications/{id}/accept` — принять предложение

Роль — `company`-владелец.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/applications/1/accept \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `200`**

```json
{
  "applicationId": 1,
  "status": "accepted"
}
```

### Ошибки

#### 409 — статус не proposed

Повторите запрос после успешного принятия.

```bash
curl -i -X POST http://localhost:8080/api/applications/1/accept \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `409`**

```json
{
  "error": "Недопустимый переход кандидатуры: accepted -> accepted"
}
```

#### 403 — роль recruiter

```bash
curl -i -X POST http://localhost:8080/api/applications/1/accept \
  -H "X-Role: recruiter"
```

**Ответ `403`**

```json
{
  "error": "Действие доступно только роли company"
}
```

#### 403 — чужая компания

```bash
curl -i -X POST http://localhost:8080/api/applications/1/accept \
  -H "X-Role: company" \
  -H "X-Company-Id: C2"
```

**Ответ `403`**

```json
{
  "error": "Действие доступно только компании-владельцу вакансии"
}
```

## `POST /api/applications/{id}/reject` — отклонить

Сначала предложите кандидата `2` на вакансию `1`. Используйте полученный `applicationId` в запросах на отказ.

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/applications \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{"candidateId":2}'
```

Роль — `company`-владелец. Причина обязательна.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/applications/2/reject \
  -H "X-Role: company" \
  -H "X-Company-Id: C1" \
  -H "Content-Type: application/json" \
  -d '{"reason":"Не подходит по опыту"}'
```

**Ответ `200`**

```json
{
  "applicationId": 2,
  "status": "rejected"
}
```

### Ошибки

#### 400 — пустая причина

Выполните до успешного отказа, пока кандидатура находится в статусе `proposed`.

```bash
curl -i -X POST http://localhost:8080/api/applications/2/reject \
  -H "X-Role: company" \
  -H "X-Company-Id: C1" \
  -H "Content-Type: application/json" \
  -d '{"reason":""}'
```

**Ответ `400`**

```json
{
  "error": "Причина отказа: обязательное поле, не должно быть пустым"
}
```

## `POST /api/applications/{id}/confirm-offer` — подтвердить офер

Роль — `company`-владелец. Только из `accepted`. Создаёт 4 пункта чек-листа.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/applications/1/confirm-offer \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `200`**

```json
{
  "applicationId": 1,
  "status": "offer_confirmed"
}
```

### Ошибки

#### 409 — статус не accepted

Выполните, пока кандидатура имеет статус `proposed`.

```bash
curl -i -X POST http://localhost:8080/api/applications/1/confirm-offer \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `409`**

```json
{
  "error": "Недопустимый переход кандидатуры: proposed -> offer_confirmed"
}
```

#### 409 — повторный confirm-offer

```bash
curl -i -X POST http://localhost:8080/api/applications/1/confirm-offer \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `409`**

```json
{
  "error": "Недопустимый переход кандидатуры: offer_confirmed -> offer_confirmed"
}
```

## `POST /api/applications/{id}/start` — выход на работу

Роль — `recruiter`. Только из `offer_confirmed`.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/applications/1/start \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
{
  "applicationId": 1,
  "status": "started"
}
```

### Ошибки

#### 409 — статус не offer_confirmed

Выполните, пока кандидатура имеет статус `proposed`.

```bash
curl -i -X POST http://localhost:8080/api/applications/2/start \
  -H "X-Role: recruiter"
```

**Ответ `409`**

```json
{
  "error": "Недопустимый переход кандидатуры: proposed -> started"
}
```

## `GET /api/applications/{id}/history` — история

### Успешный запрос

```bash
curl -i http://localhost:8080/api/applications/1/history \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
[
  {
    "fromStatus": null,
    "toStatus": "proposed",
    "changedByRole": "recruiter",
    "reason": null,
    "changedAt": "2026-12-17T13:45:00.123456Z"
  },
  {
    "fromStatus": "proposed",
    "toStatus": "accepted",
    "changedByRole": "company",
    "reason": null,
    "changedAt": "2026-12-17T13:45:01.123456Z"
  },
  {
    "fromStatus": "accepted",
    "toStatus": "offer_confirmed",
    "changedByRole": "company",
    "reason": null,
    "changedAt": "2026-12-17T13:45:02.123456Z"
  },
  {
    "fromStatus": "offer_confirmed",
    "toStatus": "started",
    "changedByRole": "recruiter",
    "reason": null,
    "changedAt": "2026-12-17T13:45:03.123456Z"
  }
]
```

### Ошибки

#### 403 — чужая компания

```bash
curl -i http://localhost:8080/api/applications/1/history \
  -H "X-Role: company" \
  -H "X-Company-Id: C2"
```

**Ответ `403`**

```json
{
  "error": "История доступна только по вакансиям вашей компании"
}
```

#### 404 — неизвестная кандидатура

```bash
curl -i http://localhost:8080/api/applications/999/history \
  -H "X-Role: recruiter"
```

**Ответ `404`**

```json
{
  "error": "Кандидатура не найдена: 999"
}
```
