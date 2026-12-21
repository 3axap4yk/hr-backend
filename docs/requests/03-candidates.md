# Кандидаты

На свежей базе уже есть кандидаты `1`, `2` и `3`. Пример списка приведён до создания новой карточки.

## `POST /api/candidates` — создать кандидата

Роль — `recruiter`.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/candidates \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{"name":"Иван","specialization":"Java","experienceYears":4,"salaryExpectation":180000}'
```

**Ответ `201`**

```json
{
  "candidateId": 4,
  "name": "Иван",
  "specialization": "Java",
  "experienceYears": 4,
  "salaryExpectation": 180000
}
```

### Ошибки

#### 400 — пустое имя

```bash
curl -i -X POST http://localhost:8080/api/candidates \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{"name":"","specialization":"Java","experienceYears":4,"salaryExpectation":180000}'
```

**Ответ `400`**

```json
{
  "error": "Имя кандидата: обязательное поле, не должно быть пустым"
}
```

#### 403 — роль company

```bash
curl -i -X POST http://localhost:8080/api/candidates \
  -H "X-Role: company" \
  -H "X-Company-Id: C1" \
  -H "Content-Type: application/json" \
  -d '{"name":"X","specialization":"Java","experienceYears":1,"salaryExpectation":100000}'
```

**Ответ `403`**

```json
{
  "error": "Действие доступно только роли recruiter"
}
```

## `GET /api/candidates` — список кандидатов

Роль — `recruiter`.

### Успешный запрос

```bash
curl -i http://localhost:8080/api/candidates \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
[
  {
    "candidateId": 1,
    "name": "Иван",
    "specialization": "Java",
    "experienceYears": 4,
    "salaryExpectation": 180000
  },
  {
    "candidateId": 2,
    "name": "Анна",
    "specialization": "Java",
    "experienceYears": 1,
    "salaryExpectation": 190000
  },
  {
    "candidateId": 3,
    "name": "Олег",
    "specialization": "QA",
    "experienceYears": 1,
    "salaryExpectation": 230000
  }
]
```

## `GET /api/candidates/{id}` — карточка кандидата

### Успешный запрос (recruiter)

```bash
curl -i http://localhost:8080/api/candidates/1 \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
{
  "candidateId": 1,
  "name": "Иван",
  "specialization": "Java",
  "experienceYears": 4,
  "salaryExpectation": 180000
}
```

### Ошибки

#### 403 — company, кандидат не предложен

```bash
curl -i http://localhost:8080/api/candidates/1 \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `403`**

```json
{
  "error": "Кандидат не предложен на вакансии вашей компании"
}
```

#### 404 — неизвестный кандидат

```bash
curl -i http://localhost:8080/api/candidates/999 \
  -H "X-Role: recruiter"
```

**Ответ `404`**

```json
{
  "error": "Кандидат не найден: 999"
}
```
