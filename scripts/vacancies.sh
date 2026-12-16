
#!/usr/bin/env bash

BASE="http://localhost:8080/api/vacancies"
PASS=0
FAIL=0

BODY=$(mktemp)
trap 'rm -f "$BODY"' EXIT

COMPANY=(-H "X-Role: company" -H "X-Company-Id: C1")
RECRUITER=(-H "X-Role: recruiter")
JSON=(-H "Content-Type: application/json")

VALID='{"title":"DevOps","specialization":"DevOps","minExperienceYears":2,"salaryBudgetMax":250000}'
EMPTY='{"title":"  ","specialization":"Java","minExperienceYears":2,"salaryBudgetMax":250000}'
FLOAT='{"title":"A","specialization":"Java","minExperienceYears":3.5,"salaryBudgetMax":250000}'

check() {
    local name="$1"
    local expected="$2"
    shift 2

    local actual
    actual=$(curl -sS --max-time 10 -o "$BODY" -w "%{http_code}" "$@")

    if [[ "$actual" == "$expected" ]]; then
        printf "\033[32m[PASS]\033[0m %s — HTTP %s\n" "$name" "$actual"
        ((PASS+=1))
    else
        printf "\033[31m[FAIL]\033[0m %s — ожидался %s, получен %s\n" \
            "$name" "$expected" "$actual"
        cat "$BODY"
        echo
        ((FAIL+=1))
    fi
}

echo "========================================"
echo "       BRIDGE360 — VACANCY TESTS"
echo "========================================"

check "Создание вакансии" 201 \
    -X POST "$BASE" "${COMPANY[@]}" "${JSON[@]}" -d "$VALID"

check "Создание рекрутером" 403 \
    -X POST "$BASE" "${RECRUITER[@]}" "${JSON[@]}" -d "$VALID"

check "Пустое название" 400 \
    -X POST "$BASE" "${COMPANY[@]}" "${JSON[@]}" -d "$EMPTY"

check "Дробный опыт" 400 \
    -X POST "$BASE" "${COMPANY[@]}" "${JSON[@]}" -d "$FLOAT"

check "Список вакансий компании" 200 \
    "$BASE" "${COMPANY[@]}"

check "Доступ к чужой вакансии" 403 \
    "$BASE/1" -H "X-Role: company" -H "X-Company-Id: C2"

check "Просмотр рекрутером" 200 \
    "$BASE/1" "${RECRUITER[@]}"

check "Несуществующая вакансия" 404 \
    "$BASE/999" "${RECRUITER[@]}"

check "Некорректный ID" 400 \
    "$BASE/abc" "${RECRUITER[@]}"

check "Отсутствие X-Role" 400 \
    "$BASE"

check "Несуществующая компания" 404 \
    "$BASE" -H "X-Role: company" -H "X-Company-Id: C9"

echo "========================================"
echo "Всего тестов: $((PASS + FAIL))"
printf "\033[32mУспешно: %s\033[0m\n" "$PASS"
printf "\033[31mОшибок:  %s\033[0m\n" "$FAIL"
echo "========================================"

if (( FAIL == 0 )); then
    echo "Все тесты пройдены!"
    exit 0
else
    echo "Обнаружены ошибки!"
    exit 1
fi
