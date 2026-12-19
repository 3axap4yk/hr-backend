Вакансии
POST /api/vacancies — создать вакансию
Роль: company.

Успешный запрос
curl.exe -i -X POST http://localhost:8080/api/vacancies -H "X-Role: company" -H "X-Company-Id: C1" -H "Content-Type: application/json" -d "{"title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000}"

Ответ 201:

{"vacancyId":3,"companyId":"C1","title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000.00,"status":"open"}

Ошибки
400 — пустой title:

curl.exe -i -X POST http://localhost:8080/api/vacancies -H "X-Role: company" -H "X-Company-Id: C1" -H "Content-Type: application/json" -d "{"title":"","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000}"

Ответ 400:

{"error":"Поле title не должно быть пустым"}

403 — роль recruiter:

curl.exe -i -X POST http://localhost:8080/api/vacancies -H "X-Role: recruiter" -H "Content-Type: application/json" -d "{"title":"X","specialization":"Java","minExperienceYears":1,"salaryBudgetMax":100000}"

Ответ 403:

{"error":"Действие доступно только роли company"}

GET /api/vacancies — список вакансий
Роль: recruiter — все, company — только свои.

Успешный запрос (recruiter)
curl.exe -i http://localhost:8080/api/vacancies -H "X-Role: recruiter"

Ответ 200:

[{"vacancyId":1,"companyId":"C1","title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000.00,"status":"open"},{"vacancyId":2,"companyId":"C2","title":"QA-инженер","specialization":"QA","minExperienceYears":2,"salaryBudgetMax":150000.00,"status":"open"}]

Ошибки
400 — без X-Role:

curl.exe -i http://localhost:8080/api/vacancies

Ответ 400:

{"error":"Не указан заголовок X-Role (recruiter или company)"}

404 — неизвестная компания:

curl.exe -i http://localhost:8080/api/vacancies -H "X-Role: company" -H "X-Company-Id: C999"

Ответ 404:

{"error":"Компания не найдена: C999"}

GET /api/vacancies/{id} — карточка вакансии
Успешный запрос
curl.exe -i http://localhost:8080/api/vacancies/1 -H "X-Role: recruiter"

Ответ 200:

{"vacancyId":1,"companyId":"C1","title":"Java-разработчик","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000.00,"status":"open","applications":[]}

Ошибки
403 — чужая вакансия для company:

curl.exe -i http://localhost:8080/api/vacancies/1 -H "X-Role: company" -H "X-Company-Id: C2"

Ответ 403:

{"error":"Вакансия принадлежит другой компании"}

404 — неизвестная вакансия:

curl.exe -i http://localhost:8080/api/vacancies/999 -H "X-Role: recruiter"

Ответ 404:

{"error":"Вакансия не найдена: 999"}

POST /api/vacancies/{id}/close — закрыть вакансию
Роль: recruiter. Нужна хотя бы одна кандидатура started.

Успешный запрос
(выполнить после того, как у V1 есть started-кандидатура — см. 05-applications.md)

curl.exe -i -X POST http://localhost:8080/api/vacancies/1/close -H "X-Role: recruiter"

Ответ 200:

{"vacancyId":1,"status":"closed"}

Ошибки
409 — нет started:

curl.exe -i -X POST http://localhost:8080/api/vacancies/1/close -H "X-Role: recruiter"

Ответ 409:

{"error":"Закрытие требует хотя бы одной кандидатуры со статусом started"}

403 — роль company:

curl.exe -i -X POST http://localhost:8080/api/vacancies/1/close -H "X-Role: company" -H "X-Company-Id: C1"

Ответ 403:

{"error":"Действие доступно только роли recruiter"}