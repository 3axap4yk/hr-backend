GET /health
Проверка работы сервиса. Заголовки не нужны.

Успешный запрос
curl.exe -i http://localhost:8080/health

Ответ 200:

{"status":"ok"}