Аналитика
GET /api/analytics/summary
Роль: recruiter — все данные, company — только свои.

Успешный запрос (recruiter)
curl.exe -i http://localhost:8080/api/analytics/summary -H "X-Role: recruiter"

Ответ 200:

{"vacancies":{"open":2,"closed":0},"applications":{"proposed":1,"accepted":0,"rejected":0,"offer_confirmed":0,"started":0}}

Успешный запрос (company)
curl.exe -i http://localhost:8080/api/analytics/summary -H "X-Role: company" -H "X-Company-Id: C1"

Ответ 200:

{"vacancies":{"open":1,"closed":0},"applications":{"proposed":1,"accepted":0,"rejected":0,"offer_confirmed":0,"started":0}}

Ошибки
400 — без X-Company-Id для company:

curl.exe -i http://localhost:8080/api/analytics/summary -H "X-Role: company"

Ответ 400:

{"error":"Для роли company нужен заголовок X-Company-Id"}

404 — неизвестная компания:

curl.exe -i http://localhost:8080/api/analytics/summary -H "X-Role: company" -H "X-Company-Id: C999"

Ответ 404:

{"error":"Компания не найдена: C999"}

GET /api/analytics/proposals-by-vacancy
Роль: recruiter — все вакансии, company — только свои.

Успешный запрос (recruiter)
curl.exe -i http://localhost:8080/api/analytics/proposals-by-vacancy -H "X-Role: recruiter"

Ответ 200:

[{"vacancyId":1,"title":"Java-разработчик","companyId":"C1","proposals":1},{"vacancyId":2,"title":"QA-инженер","companyId":"C2","proposals":0}]