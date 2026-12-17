Примеры запросов и ответов
Все примеры воспроизводимы на локально запущенном сервисе.

Запуск
Поднять БД: docker compose up -d, дождаться healthy.

Запустить приложение: hr.backend.Main в IntelliJ (порт 8080).

Проверить: curl.exe http://localhost:8080/health.

Базовый URL
http://localhost:8080

Заголовки
Заголовок	                Значения	                Когда обязателен
X-Role	                    recruiter или company	    всегда, кроме /health
X-Company-Id	            C1 или C2	                всегда для роли company

Формат ошибок
{"error": "Понятное описание причины"}

Код	    Когда
400	    некорректные данные, пустая причина, неверный заголовок роли
403	    действие недоступно роли или данные чужой компании
404	    объект не найден
409	    конфликт статуса, повторное предложение, закрытая вакансия

Содержание
Файл	            Маршруты
01-health.md	    GET /health
02-vacancies.md	    POST/GET /api/vacancies, GET /api/vacancies/{id}, POST /api/vacancies/{id}/close
03-candidates.md	POST/GET /api/candidates, GET /api/candidates/{id}
04-matching.md	    GET /api/vacancies/{id}/matches
05-applications.md	POST /api/vacancies/{id}/applications, accept, reject, confirm-offer, start, history
06-checklist.md	    GET /api/applications/{id}/checklist, POST .../checklist/{itemId}/complete
07-analytics.md	    GET /api/analytics/summary, GET /api/analytics/proposals-by-vacancy
08-extra.md	        GET /api/vacancies/{id}/applications.csv
