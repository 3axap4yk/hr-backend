Подбор кандидатов
GET /api/vacancies/{id}/matches
Роль: recruiter. Вакансия должна быть open (иначе 409).

Успешный запрос (V1)
curl.exe -i http://localhost:8080/api/vacancies/1/matches -H "X-Role: recruiter"

Ответ 200:

{"vacancyId":1,"matches":[{"candidateId":1,"name":"Иван","totalScore":3,"criteria":{"specialization":{"score":1,"explanation":"Специализация совпадает: Java и Java"},"experience":{"score":1,"explanation":"Опыт 4 года, требуется 3 года"},"salary":{"score":1,"explanation":"Ожидания 180000 не превышают бюджет 200000"}}},{"candidateId":2,"name":"Анна","totalScore":2,"criteria":{"specialization":{"score":1,"explanation":"Специализация совпадает: Java и Java"},"experience":{"score":0,"explanation":"Опыт 1 год, требуется 3 года"},"salary":{"score":1,"explanation":"Ожидания 190000 не превышают бюджет 200000"}}},{"candidateId":3,"name":"Олег","totalScore":0,"criteria":{"specialization":{"score":0,"explanation":"Специализации различаются: QA и Java"},"experience":{"score":0,"explanation":"Опыт 1 год, требуется 3 года"},"salary":{"score":0,"explanation":"Ожидания 230000 превышают бюджет 200000"}}}]}

Ошибки
403 — роль company:

curl.exe -i http://localhost:8080/api/vacancies/1/matches -H "X-Role: company" -H "X-Company-Id: C1"

Ответ 403:

{"error":"Действие доступно только роли recruiter"}

404 — неизвестная вакансия:

curl.exe -i http://localhost:8080/api/vacancies/999/matches -H "X-Role: recruiter"

Ответ 404:

{"error":"Вакансия не найдена: 999"}

409 — закрытая вакансия:

(если вакансия закрыта)

curl.exe -i http://localhost:8080/api/vacancies/1/matches -H "X-Role: recruiter"

Ответ 409:

{"error":"Подбор доступен только для открытой вакансии"}