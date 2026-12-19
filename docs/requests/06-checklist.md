Чек-лист релокации
GET /api/applications/{id}/checklist
Роль: recruiter. Если чек-листа нет — 409.

Успешный запрос
(выполнить после confirm-offer)

curl.exe -i http://localhost:8080/api/applications/1/checklist -H "X-Role: recruiter"

Ответ 200:

[{"itemId":1,"applicationId":1,"itemName":"разрешение на работу","completed":false},{"itemId":2,"applicationId":1,"itemName":"виза","completed":false},{"itemId":3,"applicationId":1,"itemName":"жильё","completed":false},{"itemId":4,"applicationId":1,"itemName":"первичное обустройство","completed":false}]

Ошибки
409 — чек-листа нет:

curl.exe -i http://localhost:8080/api/applications/999/checklist -H "X-Role: recruiter"

Ответ 409:

{"error":"Чек-лист ещё не создан (нужен подтверждённый офер)"}

403 — роль company:

curl.exe -i http://localhost:8080/api/applications/1/checklist -H "X-Role: company" -H "X-Company-Id: C1"

Ответ 403:

{"error":"Действие доступно только роли recruiter"}

POST /api/applications/{id}/checklist/{itemId}/complete
Роль: recruiter. Идемпотентно.

Успешный запрос
curl.exe -i -X POST http://localhost:8080/api/applications/1/checklist/1/complete -H "X-Role: recruiter"

Ответ 200:

{"itemId":1,"applicationId":1,"itemName":"разрешение на работу","completed":true}

Ошибки
404 — чужой пункт:

curl.exe -i -X POST http://localhost:8080/api/applications/1/checklist/999999/complete -H "X-Role: recruiter"

Ответ 404:

{"error":"Пункт чек-листа не найден у этой кандидатуры: 999999"}