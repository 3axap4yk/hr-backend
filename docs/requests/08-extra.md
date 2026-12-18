Дополнительно: CSV-выгрузка
GET /api/vacancies/{id}/applications.csv
Роль: recruiter — любую вакансию, company — только свою.

Успешный запрос
curl.exe -i http://localhost:8080/api/vacancies/1/applications.csv -H "X-Role: recruiter"

Ответ 200, Content-Type: text/csv; charset=utf-8:

applicationId,candidateId,candidateName,specialization,experienceYears,salaryExpectation,status
1,1,Иван,Java,4,180000.00,proposed

Ошибки
403 — чужая компания:

curl.exe -i http://localhost:8080/api/vacancies/1/applications.csv -H "X-Role: company" -H "X-Company-Id: C2"

Ответ 403:

{"error":"Вакансия принадлежит другой компании"}

404 — неизвестная вакансия:

curl.exe -i http://localhost:8080/api/vacancies/999/applications.csv -H "X-Role: recruiter"

Ответ 404:

{"error":"Вакансия не найдена: 999"}