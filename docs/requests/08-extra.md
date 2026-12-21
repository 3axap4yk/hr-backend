# Дополнительная выгрузка в CSV

Пример ответа приведён для открытой вакансии `1` после первого предложения и до изменения статуса кандидатуры.

## `GET /api/vacancies/{id}/applications.csv`

Роль — `recruiter` — любую вакансию, `company` — только свою.

### Успешный запрос

```bash
curl -i http://localhost:8080/api/vacancies/1/applications.csv \
  -H "X-Role: recruiter"
```

**Ответ `200`** с `Content-Type: text/csv; charset=utf-8`.

```csv
applicationId,candidateId,candidateName,specialization,experienceYears,salaryExpectation,status
1,1,Иван,Java,4,180000.00,proposed
```

### Ошибки

#### 403 — чужая компания

```bash
curl -i http://localhost:8080/api/vacancies/1/applications.csv \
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
curl -i http://localhost:8080/api/vacancies/999/applications.csv \
  -H "X-Role: recruiter"
```

**Ответ `404`**

```json
{
  "error": "Вакансия не найдена: 999"
}
```
