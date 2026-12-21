# Вакансии

На свежей базе вакансии `1` и `2` уже существуют. Пример списка приведён до создания новой вакансии.

## `POST /api/vacancies` — создать вакансию

Роль — `company`.

### Успешный запрос

```bash
curl -i -X POST http://localhost:8080/api/vacancies \
  -H "X-Role: company" \
  -H "X-Company-Id: C1" \
  -H "Content-Type: application/json" \
  -d '{"title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000}'
```

**Ответ `201`**

```json
{
  "vacancyId": 3,
  "companyId": "C1",
  "title": "Java-разработчик",
  "specialization": "Java",
  "minExperienceYears": 3,
  "salaryBudgetMax": 200000,
  "status": "open"
}
```

### Ошибки

#### 400 — пустой title

```bash
curl -i -X POST http://localhost:8080/api/vacancies \
  -H "X-Role: company" \
  -H "X-Company-Id: C1" \
  -H "Content-Type: application/json" \
  -d '{"title":"","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000}'
```

**Ответ `400`**

```json
{
  "error": "Поле title не должно быть пустым"
}
```

#### 403 — роль recruiter

```bash
curl -i -X POST http://localhost:8080/api/vacancies \
  -H "X-Role: recruiter" \
  -H "Content-Type: application/json" \
  -d '{"title":"X","specialization":"Java","minExperienceYears":1,"salaryBudgetMax":100000}'
```

**Ответ `403`**

```json
{
  "error": "Действие доступно только роли company"
}
```

## `GET /api/vacancies` — список вакансий

Роль — `recruiter` — все, `company` — только свои.

### Успешный запрос (recruiter)

```bash
curl -i http://localhost:8080/api/vacancies \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
[
  {
    "vacancyId": 1,
    "companyId": "C1",
    "title": "Java-разработчик",
    "specialization": "Java",
    "minExperienceYears": 3,
    "salaryBudgetMax": 200000,
    "status": "open"
  },
  {
    "vacancyId": 2,
    "companyId": "C2",
    "title": "QA-инженер",
    "specialization": "QA",
    "minExperienceYears": 2,
    "salaryBudgetMax": 150000,
    "status": "open"
  }
]
```

### Ошибки

#### 400 — без X-Role

```bash
curl -i http://localhost:8080/api/vacancies
```

**Ответ `400`**

```json
{
  "error": "Не указан заголовок X-Role (recruiter или company)"
}
```

#### 404 — неизвестная компания

```bash
curl -i http://localhost:8080/api/vacancies \
  -H "X-Role: company" \
  -H "X-Company-Id: C999"
```

**Ответ `404`**

```json
{
  "error": "Компания не найдена: C999"
}
```

## `GET /api/vacancies/{id}` — карточка вакансии

### Успешный запрос

```bash
curl -i http://localhost:8080/api/vacancies/1 \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
{
  "vacancyId": 1,
  "companyId": "C1",
  "title": "Java-разработчик",
  "specialization": "Java",
  "minExperienceYears": 3,
  "salaryBudgetMax": 200000,
  "status": "open",
  "applications": []
}
```

### Ошибки

#### 403 — чужая вакансия для company

```bash
curl -i http://localhost:8080/api/vacancies/1 \
  -H "X-Role: company" \
  -H "X-Company-Id: C2"
```

**Ответ `403`**

```json
{
  "error": "Вакансия принадлежит другой компании"
}
```

#### 404 — неизвестная вакансия

```bash
curl -i http://localhost:8080/api/vacancies/999 \
  -H "X-Role: recruiter"
```

**Ответ `404`**

```json
{
  "error": "Вакансия не найдена: 999"
}
```

## `POST /api/vacancies/{id}/close` — закрыть вакансию

Роль — `recruiter`. Нужна хотя бы одна кандидатура `started`.

### Успешный запрос

Выполните после того, как кандидатура по вакансии `1` получит статус `started`. См. [примеры для кандидатур](05-applications.md).

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/close \
  -H "X-Role: recruiter"
```

**Ответ `200`**

```json
{
  "vacancyId": 1,
  "status": "closed"
}
```

### Ошибки

#### 409 — нет кандидатуры в статусе `started`

Выполните до регистрации первого выхода на работу по вакансии `1`.

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/close \
  -H "X-Role: recruiter"
```

**Ответ `409`**

```json
{
  "error": "Закрытие требует хотя бы одной кандидатуры со статусом started"
}
```

#### 403 — роль company

```bash
curl -i -X POST http://localhost:8080/api/vacancies/1/close \
  -H "X-Role: company" \
  -H "X-Company-Id: C1"
```

**Ответ `403`**

```json
{
  "error": "Действие доступно только роли recruiter"
}
```
