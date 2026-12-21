# Чек-лист релокации

Подставляйте фактические `applicationId` и `itemId` из ответов API. В примерах кандидатуре `1` подтверждён офер, а кандидатура `2` существует и ещё без чек-листа.

## `GET /api/applications/{id}/checklist`

Роль — `recruiter`. Если чек-листа нет — 409.

### Успешный запрос

Выполните после подтверждения офера.

```bash
curl -i http://localhost:8080/api/applications/1/checklist \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
[
  {
    "itemId": 1,
    "applicationId": 1,
    "itemName": "разрешение на работу",
    "completed": false
  },
  {
    "itemId": 2,
    "applicationId": 1,
    "itemName": "виза",
    "completed": false
  },
  {
    "itemId": 3,
    "applicationId": 1,
    "itemName": "жильё",
    "completed": false
  },
  {
    "itemId": 4,
    "applicationId": 1,
    "itemName": "первичное обустройство",
    "completed": false
  }
]
```

### Ошибки

#### 409 — чек-листа нет

```bash
curl -i http://localhost:8080/api/applications/2/checklist \
  -H "X-Role: recruiter"
```

**Ответ `409`**

```json
{
  "error": "Чек-лист ещё не создан (нужен подтверждённый офер)"
}
```

#### 403 — роль company

```bash
curl -i http://localhost:8080/api/applications/1/checklist \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `403`**

```json
{
  "error": "Действие доступно только роли recruiter"
}
```

## `POST /api/applications/{id}/checklist/{itemId}/complete`

Роль — `recruiter`. Повторная отметка возвращает тот же пункт.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/applications/1/checklist/1/complete \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
{
  "itemId": 1,
  "applicationId": 1,
  "itemName": "разрешение на работу",
  "completed": true
}
```

### Ошибки

#### 404 — пункт отсутствует у кандидатуры

```bash
curl -i -X POST http://localhost:8080/api/applications/1/checklist/999999/complete \
  -H "X-Role: recruiter"
```

**Ответ `404`**

```json
{
  "error": "Пункт чек-листа не найден у этой кандидатуры: 999999"
}
```
