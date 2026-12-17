#!/usr/bin/env bash
# Сквозная проверка всех 12 сценариев ТЗ через HTTP с проверкой состояния БД.
#
# Требования: bash, curl, python3, docker (для SQL-проверок состояния БД).
#
# Порядок запуска:
#   1. Свежая БД (данные удалятся, сид зальётся заново):
#        docker compose down -v
#        docker compose up -d
#   2. Запустить приложение (Main в IDE или java -jar target/hr-backend-1.0-SNAPSHOT.jar)
#   3. bash scripts/e2e.sh
#   4. Перезапустить приложение и БД (docker compose restart postgres, затем приложение снова)
#   5. bash scripts/e2e.sh --after-restart     (проверка сохранности данных)
#
# Переменные окружения:
#   BASE  адрес сервиса (по умолчанию http://localhost:8080)
#   PSQL  команда, которая читает SQL из stdin и печатает результат без оформления.
#         По умолчанию: docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -At'

BASE="${BASE:-http://localhost:8080}"
PSQL="${PSQL:-docker compose exec -T postgres sh -c 'psql -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" -At'}"
STATE="${TMPDIR:-/tmp}/hr-e2e-state"
PY="$(command -v python3 || command -v python)"
BODY="$(mktemp)"
trap 'rm -f "$BODY"' EXIT

R=(-H 'X-Role: recruiter')
C1=(-H 'X-Role: company' -H 'X-Company-Id: C1')
C2=(-H 'X-Role: company' -H 'X-Company-Id: C2')
J=(-H 'Content-Type: application/json')

PASS=0
FAIL=0

sql() { printf '%s\n' "$1" | bash -c "$PSQL" 2>/dev/null | tr -d '\r'; }

call() {
    local expected="$1" label="$2"
    shift 2
    local code
    code=$(curl -sS --max-time 10 -o "$BODY" -w '%{http_code}' "$@")
    if [[ "$code" == "$expected" ]]; then
        PASS=$((PASS + 1)); echo "[ok]   $label ($code)"
    else
        FAIL=$((FAIL + 1)); echo "[FAIL] $label: ожидался $expected, получен $code: $(head -c 200 "$BODY")"
    fi
}

eq() {
    if [[ "$2" == "$3" ]]; then
        PASS=$((PASS + 1)); echo "[ok]   $1 ($2)"
    else
        FAIL=$((FAIL + 1)); echo "[FAIL] $1: ожидалось '$3', получено '$2'"
    fi
}

# Достаёт значение из JSON последнего ответа: jget "d['status']"
jget() { "$PY" -c "import json,sys; d=json.load(open(sys.argv[1])); print(eval(sys.argv[2]))" "$BODY" "$1" 2>/dev/null; }

summary() {
    echo
    echo "ИТОГО: успешно $PASS, ошибок $FAIL"
    [[ "$FAIL" -eq 0 ]] && echo "Все проверки пройдены." || echo "Есть ошибки."
    [[ "$FAIL" -eq 0 ]]
}

# ---------------------------------------------------------------- после перезапуска
if [[ "$1" == "--after-restart" ]]; then
    [[ -f "$STATE" ]] || { echo "Нет файла состояния $STATE: сначала выполните bash scripts/e2e.sh"; exit 2; }
    # shellcheck disable=SC1090
    source "$STATE"
    echo "## сохранность данных после перезапуска"
    call 200 "история кандидатуры доступна" "$BASE/api/applications/$A2/history" "${R[@]}"
    eq "записей истории у кандидатуры" "$(jget "len(d)")" "4"
    eq "первая запись: создание рекрутером" "$(jget "(d[0]['fromStatus'], d[0]['toStatus'], d[0]['changedByRole'])")" "(None, 'proposed', 'recruiter')"
    eq "всего записей истории как до перезапуска" "$(sql 'select count(*) from application_history')" "$HISTORY_TOTAL"
    call 200 "чек-лист доступен" "$BASE/api/applications/$A2/checklist" "${R[@]}"
    eq "отмеченных пунктов" "$(jget "sum(1 for i in d if i['completed'])")" "2"
    eq "вакансия V1 закрыта" "$(sql 'select status from vacancies where vacancy_id=1')" "closed"
    call 200 "сводка рекрутера" "$BASE/api/analytics/summary" "${R[@]}"
    eq "сводка совпадает с до перезапуска" "$(jget "d")" "$SUMMARY"
    summary
    exit $?
fi

# ---------------------------------------------------------------- подготовка
echo "========================================"
echo "   СКВОЗНАЯ ПРОВЕРКА СЦЕНАРИЕВ ТЗ"
echo "========================================"
curl -sS --max-time 5 -o /dev/null "$BASE/health" || { echo "Сервис не отвечает на $BASE. Запустите приложение."; exit 2; }
APPS=$(sql 'select count(*) from applications')
if [[ "$APPS" != "0" ]]; then
    echo "БД не свежая (кандидатур: ${APPS:-?}) или нет доступа к БД."
    echo "Выполните по очереди: docker compose down -v ; docker compose up -d ; перезапустите приложение."
    exit 2
fi

echo "## сценарий 2: подбор"
call 200 "подбор по V1" "$BASE/api/vacancies/1/matches" "${R[@]}"
eq "V1: порядок и баллы" "$(jget "[(m['candidateId'],m['totalScore']) for m in d['matches']]")" "[(1, 3), (2, 2), (3, 0)]"
call 200 "подбор по V2" "$BASE/api/vacancies/2/matches" "${R[@]}"
eq "V2: порядок и баллы" "$(jget "[(m['candidateId'],m['totalScore']) for m in d['matches']]")" "[(1, 1), (3, 1), (2, 0)]"
call 403 "подбор доступен только рекрутеру" "$BASE/api/vacancies/1/matches" "${C1[@]}"

echo "## сценарий 1: создание вакансии и кандидата, валидация"
V='{"title":"DevOps","specialization":"DevOps","minExperienceYears":2,"salaryBudgetMax":250000}'
call 201 "создание вакансии компанией" -X POST "$BASE/api/vacancies" "${C1[@]}" "${J[@]}" -d "$V"
eq "статус новой вакансии" "$(jget "(d['status'], d['companyId'])")" "('open', 'C1')"
call 403 "создание вакансии рекрутером" -X POST "$BASE/api/vacancies" "${R[@]}" "${J[@]}" -d "$V"
call 400 "вакансия: пустое название" -X POST "$BASE/api/vacancies" "${C1[@]}" "${J[@]}" -d '{"title":" ","specialization":"Java","minExperienceYears":2,"salaryBudgetMax":250000}'
call 400 "вакансия: дробный опыт" -X POST "$BASE/api/vacancies" "${C1[@]}" "${J[@]}" -d '{"title":"A","specialization":"Java","minExperienceYears":3.5,"salaryBudgetMax":250000}'
call 400 "вакансия: бюджет 0" -X POST "$BASE/api/vacancies" "${C1[@]}" "${J[@]}" -d '{"title":"A","specialization":"Java","minExperienceYears":1,"salaryBudgetMax":0}'
call 201 "создание кандидата рекрутером" -X POST "$BASE/api/candidates" "${R[@]}" "${J[@]}" -d '{"name":"Пётр","specialization":"Java","experienceYears":6,"salaryExpectation":150000}'
K4=$(jget "d['candidateId']")
call 403 "создание кандидата компанией" -X POST "$BASE/api/candidates" "${C1[@]}" "${J[@]}" -d '{"name":"Z","specialization":"Java","experienceYears":6,"salaryExpectation":150000}'
call 400 "кандидат: пустое имя" -X POST "$BASE/api/candidates" "${R[@]}" "${J[@]}" -d '{"name":"","specialization":"Java","experienceYears":6,"salaryExpectation":150000}'
call 400 "кандидат: отрицательный опыт" -X POST "$BASE/api/candidates" "${R[@]}" "${J[@]}" -d '{"name":"Z","specialization":"Java","experienceYears":-1,"salaryExpectation":150000}'
call 400 "нет заголовка X-Role" "$BASE/api/vacancies"
call 404 "несуществующая компания" "$BASE/api/vacancies" -H 'X-Role: company' -H 'X-Company-Id: C9'
call 404 "несуществующая вакансия" "$BASE/api/vacancies/999" "${R[@]}"
call 400 "некорректный id" "$BASE/api/vacancies/abc" "${R[@]}"

echo "## сценарии 3, 4: предложение и отказ"
call 201 "предложить K1 на V1" -X POST "$BASE/api/vacancies/1/applications" "${R[@]}" "${J[@]}" -d '{"candidateId":1}'
A1=$(jget "d['applicationId']")
eq "статус proposed" "$(jget "d['status']")" "proposed"
call 200 "компания видит кандидатуру в карточке вакансии" "$BASE/api/vacancies/1" "${C1[@]}"
eq "id и статус в карточке" "$(jget "[(a['applicationId'],a['status']) for a in d['applications']]")" "[($A1, 'proposed')]"
call 200 "компания видит карточку предложенного кандидата" "$BASE/api/candidates/1" "${C1[@]}"
call 403 "другая компания не видит этого кандидата" "$BASE/api/candidates/1" "${C2[@]}"
call 403 "компания не видит непредложенного кандидата" "$BASE/api/candidates/3" "${C1[@]}"
call 200 "компания отклоняет с причиной" -X POST "$BASE/api/applications/$A1/reject" "${C1[@]}" "${J[@]}" -d '{"reason":"Не подходит по опыту"}'
eq "статус rejected" "$(jget "d['status']")" "rejected"
eq "причина сохранена в истории" "$(sql "select rejection_reason from application_history where application_id=$A1 and to_status='rejected'")" "Не подходит по опыту"
call 409 "офер у отклонённой кандидатуры" -X POST "$BASE/api/applications/$A1/confirm-offer" "${C1[@]}"

echo "## сценарии 5, 11: недопустимый переход, ошибки, дубли"
call 201 "предложить K2 на V1" -X POST "$BASE/api/vacancies/1/applications" "${R[@]}" "${J[@]}" -d '{"candidateId":2}'
A2=$(jget "d['applicationId']")
call 409 "офер напрямую из proposed" -X POST "$BASE/api/applications/$A2/confirm-offer" "${C1[@]}"
eq "статус не изменился" "$(sql "select status from applications where application_id=$A2")" "proposed"
eq "история не пополнилась" "$(sql "select count(*) from application_history where application_id=$A2")" "1"
call 409 "повторное предложение той же пары" -X POST "$BASE/api/vacancies/1/applications" "${R[@]}" "${J[@]}" -d '{"candidateId":2}'
eq "в БД одна запись пары" "$(sql 'select count(*) from applications where vacancy_id=1 and candidate_id=2')" "1"
call 201 "предложить K3 на V1" -X POST "$BASE/api/vacancies/1/applications" "${R[@]}" "${J[@]}" -d '{"candidateId":3}'
A3=$(jget "d['applicationId']")
call 400 "отказ с пустой причиной" -X POST "$BASE/api/applications/$A3/reject" "${C1[@]}" "${J[@]}" -d '{"reason":"  "}'
call 400 "отказ без тела запроса" -X POST "$BASE/api/applications/$A3/reject" "${C1[@]}"
eq "статус после ошибок не изменился" "$(sql "select status from applications where application_id=$A3")" "proposed"
call 404 "предложить несуществующего кандидата" -X POST "$BASE/api/vacancies/1/applications" "${R[@]}" "${J[@]}" -d '{"candidateId":999}'
call 400 "предложить без candidateId" -X POST "$BASE/api/vacancies/1/applications" "${R[@]}" "${J[@]}" -d '{}'
call 403 "компания пытается предложить кандидата" -X POST "$BASE/api/vacancies/1/applications" "${C1[@]}" "${J[@]}" -d '{"candidateId":1}'
call 404 "принять несуществующую кандидатуру" -X POST "$BASE/api/applications/9999/accept" "${C1[@]}"

echo "## сценарий 10: права доступа"
call 403 "рекрутер принимает предложение" -X POST "$BASE/api/applications/$A2/accept" "${R[@]}"
call 403 "чужая компания принимает предложение" -X POST "$BASE/api/applications/$A2/accept" "${C2[@]}"
call 403 "чужая компания смотрит вакансию" "$BASE/api/vacancies/1" "${C2[@]}"
call 403 "чужая компания смотрит историю" "$BASE/api/applications/$A2/history" "${C2[@]}"
call 200 "рекрутер смотрит историю" "$BASE/api/applications/$A2/history" "${R[@]}"

echo "## сценарий 6: принять и подтвердить офер"
call 200 "компания принимает предложение" -X POST "$BASE/api/applications/$A2/accept" "${C1[@]}"
call 403 "рекрутер подтверждает офер" -X POST "$BASE/api/applications/$A2/confirm-offer" "${R[@]}"
call 403 "чужая компания подтверждает офер" -X POST "$BASE/api/applications/$A2/confirm-offer" "${C2[@]}"
call 200 "компания подтверждает офер" -X POST "$BASE/api/applications/$A2/confirm-offer" "${C1[@]}"
eq "статус offer_confirmed" "$(jget "d['status']")" "offer_confirmed"
eq "создано 4 пункта чек-листа" "$(sql "select count(*) from relocation_checklist_items where application_id=$A2")" "4"
call 409 "повторное подтверждение офера" -X POST "$BASE/api/applications/$A2/confirm-offer" "${C1[@]}"
eq "пунктов по-прежнему 4" "$(sql "select count(*) from relocation_checklist_items where application_id=$A2")" "4"
eq "история без дублей (3 записи)" "$(sql "select count(*) from application_history where application_id=$A2")" "3"

echo "## сценарий 7: чек-лист"
call 200 "чек-лист для рекрутера" "$BASE/api/applications/$A2/checklist" "${R[@]}"
eq "4 пункта в ответе" "$(jget "len(d)")" "4"
eq "пункты не выполнены" "$(jget "[i['completed'] for i in d]")" "[False, False, False, False]"
ITEM1=$(jget "d[0]['itemId']"); ITEM2=$(jget "d[1]['itemId']")
call 403 "чек-лист недоступен компании" "$BASE/api/applications/$A2/checklist" "${C1[@]}"
call 409 "чек-лист до подтверждения офера" "$BASE/api/applications/$A3/checklist" "${R[@]}"
call 200 "отметить пункт" -X POST "$BASE/api/applications/$A2/checklist/$ITEM1/complete" "${R[@]}"
eq "пункт выполнен" "$(jget "d['completed']")" "True"
call 200 "повторная отметка" -X POST "$BASE/api/applications/$A2/checklist/$ITEM1/complete" "${R[@]}"
eq "дубля пункта нет" "$(sql "select count(*) from relocation_checklist_items where application_id=$A2")" "4"
call 404 "несуществующий пункт" -X POST "$BASE/api/applications/$A2/checklist/99999/complete" "${R[@]}"
call 403 "компания отмечает пункт" -X POST "$BASE/api/applications/$A2/checklist/$ITEM1/complete" "${C1[@]}"

echo "## сценарии 8, 9: выход на работу и закрытие вакансии"
call 403 "компания фиксирует выход" -X POST "$BASE/api/applications/$A2/start" "${C1[@]}"
call 409 "выход у кандидатуры в статусе proposed" -X POST "$BASE/api/applications/$A3/start" "${R[@]}"
call 409 "закрытие V2 без вышедшего кандидата" -X POST "$BASE/api/vacancies/2/close" "${R[@]}"
call 409 "закрытие V1 до выхода кандидата" -X POST "$BASE/api/vacancies/1/close" "${R[@]}"
eq "V2 осталась открытой" "$(sql 'select status from vacancies where vacancy_id=2')" "open"
call 200 "рекрутер фиксирует выход" -X POST "$BASE/api/applications/$A2/start" "${R[@]}"
eq "статус started" "$(jget "d['status']")" "started"
call 403 "компания закрывает вакансию" -X POST "$BASE/api/vacancies/1/close" "${C1[@]}"
call 200 "рекрутер закрывает V1" -X POST "$BASE/api/vacancies/1/close" "${R[@]}"
call 409 "повторное закрытие" -X POST "$BASE/api/vacancies/1/close" "${R[@]}"
call 409 "предложение на закрытую вакансию" -X POST "$BASE/api/vacancies/1/applications" "${R[@]}" "${J[@]}" -d "{\"candidateId\":$K4}"
call 409 "принять предложение на закрытой вакансии" -X POST "$BASE/api/applications/$A3/accept" "${C1[@]}"
eq "статус кандидатуры не изменился" "$(sql "select status from applications where application_id=$A3")" "proposed"
call 200 "чек-лист доступен после закрытия" "$BASE/api/applications/$A2/checklist" "${R[@]}"
call 200 "отметка пункта после закрытия" -X POST "$BASE/api/applications/$A2/checklist/$ITEM2/complete" "${R[@]}"
call 409 "подбор по закрытой вакансии" "$BASE/api/vacancies/1/matches" "${R[@]}"

echo "## сценарий 12: сводка, CSV, аналитика по вакансиям"
call 201 "предложить K1 на V2" -X POST "$BASE/api/vacancies/2/applications" "${R[@]}" "${J[@]}" -d '{"candidateId":1}'
call 200 "сводка рекрутера" "$BASE/api/analytics/summary" "${R[@]}"
eq "вакансии совпадают с БД" "$(jget "(d['vacancies']['open'],d['vacancies']['closed'])")" "($(sql "select count(*) from vacancies where status='open'"), $(sql "select count(*) from vacancies where status='closed'"))"
STATUSES="proposed accepted rejected offer_confirmed started"
EXPECTED="["; for s in $STATUSES; do EXPECTED+="$(sql "select count(*) from applications where status='$s'"), "; done; EXPECTED="${EXPECTED%, }]"
eq "кандидатуры совпадают с БД" "$(jget "[d['applications'][k] for k in ['proposed','accepted','rejected','offer_confirmed','started']]")" "$EXPECTED"
SUMMARY=$(jget "d")
call 200 "сводка компании C1" "$BASE/api/analytics/summary" "${C1[@]}"
eq "C1: только своя вакансия (открытых 1 из-за новой, закрытая 1)" "$(jget "(d['vacancies']['open'],d['vacancies']['closed'])")" "(1, 1)"
call 200 "сводка компании C2" "$BASE/api/analytics/summary" "${C2[@]}"
eq "C2: одна открытая вакансия, одно предложение" "$(jget "(d['vacancies']['open'],d['vacancies']['closed'],d['applications']['proposed'])")" "(1, 0, 1)"
call 200 "CSV для владельца вакансии" "$BASE/api/vacancies/1/applications.csv" "${C1[@]}"
call 403 "CSV чужой вакансии" "$BASE/api/vacancies/1/applications.csv" "${C2[@]}"
call 200 "предложения по вакансиям" "$BASE/api/analytics/proposals-by-vacancy" "${R[@]}"

# состояние для проверки после перезапуска
{
    echo "A2=$A2"
    echo "HISTORY_TOTAL=$(sql 'select count(*) from application_history')"
    printf 'SUMMARY=%q\n' "$SUMMARY"
} > "$STATE"
echo
echo "Теперь перезапустите приложение и БД, затем: bash scripts/e2e.sh --after-restart"
summary
