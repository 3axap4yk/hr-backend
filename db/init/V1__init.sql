-- Компании
CREATE TABLE companies (
                           company_id   VARCHAR(50) PRIMARY KEY,
                           name         VARCHAR(255) NOT NULL
);

-- Вакансии
CREATE TABLE vacancies (
                           vacancy_id           BIGSERIAL PRIMARY KEY,
                           company_id           VARCHAR(50) NOT NULL,
                           title                VARCHAR(255) NOT NULL CHECK (length(trim(title)) > 0),
                           specialization       VARCHAR(100) NOT NULL CHECK (length(trim(specialization)) > 0),
                           min_experience_years INT NOT NULL CHECK (min_experience_years >= 0),
                           salary_budget_max    NUMERIC(15,2) NOT NULL CHECK (salary_budget_max > 0),
                           status               VARCHAR(20) NOT NULL DEFAULT 'open' CHECK (status IN ('open','closed')),
                           CONSTRAINT fk_vacancy_company FOREIGN KEY (company_id) REFERENCES companies(company_id)
);

-- Кандидаты
CREATE TABLE candidates (
                            candidate_id       BIGSERIAL PRIMARY KEY,
                            name               VARCHAR(255) NOT NULL CHECK (length(trim(name)) > 0),
                            specialization     VARCHAR(100) NOT NULL CHECK (length(trim(specialization)) > 0),
                            experience_years   INT NOT NULL CHECK (experience_years >= 0),
                            salary_expectation NUMERIC(15,2) NOT NULL CHECK (salary_expectation > 0)
);

-- Кандидатуры (Связка)
CREATE TABLE applications (
                              application_id BIGSERIAL PRIMARY KEY,
                              vacancy_id     BIGINT NOT NULL,
                              candidate_id   BIGINT NOT NULL,
                              status         VARCHAR(30) NOT NULL CHECK (status IN ('proposed','accepted','rejected','offer_confirmed','started')),
                              created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
                              updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
                              CONSTRAINT fk_app_vacancy   FOREIGN KEY (vacancy_id)   REFERENCES vacancies(vacancy_id),
                              CONSTRAINT fk_app_candidate FOREIGN KEY (candidate_id) REFERENCES candidates(candidate_id),
                              CONSTRAINT uq_app_vacancy_candidate UNIQUE (vacancy_id, candidate_id)
);

-- История переходов
CREATE TABLE application_history (
                                     history_id       BIGSERIAL PRIMARY KEY,
                                     application_id   BIGINT NOT NULL,
                                     from_status      VARCHAR(30),
                                     to_status        VARCHAR(30) NOT NULL,
                                     changed_by_role  VARCHAR(20) NOT NULL CHECK (changed_by_role IN ('recruiter','company')),
                                     rejection_reason VARCHAR(500),
                                     changed_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
                                     CONSTRAINT fk_hist_application FOREIGN KEY (application_id) REFERENCES applications(application_id) ON DELETE CASCADE,
                                     CONSTRAINT chk_hist_from_status CHECK (from_status IS NULL OR from_status IN ('proposed','accepted','rejected','offer_confirmed','started')),
                                     CONSTRAINT chk_hist_to_status   CHECK (to_status IN ('proposed','accepted','rejected','offer_confirmed','started')),
                                     CONSTRAINT chk_hist_reject_reason CHECK (to_status <> 'rejected' OR (rejection_reason IS NOT NULL AND length(trim(rejection_reason)) > 0))
);

-- Чек-лист релокации
CREATE TABLE relocation_checklist_items (
                                            item_id        BIGSERIAL PRIMARY KEY,
                                            application_id BIGINT NOT NULL,
                                            item_name      VARCHAR(255) NOT NULL,
                                            completed      BOOLEAN NOT NULL DEFAULT FALSE,
                                            CONSTRAINT fk_checklist_application FOREIGN KEY (application_id) REFERENCES applications(application_id) ON DELETE CASCADE,
                                            CONSTRAINT uq_checklist_app_item UNIQUE (application_id, item_name)
);

-- Индексы на внешние ключи
CREATE INDEX idx_applications_vacancy_id     ON applications(vacancy_id);
CREATE INDEX idx_applications_candidate_id   ON applications(candidate_id);
CREATE INDEX idx_applications_status         ON applications(status);
CREATE INDEX idx_history_application_id      ON application_history(application_id);
CREATE INDEX idx_history_changed_at          ON application_history(changed_at);
CREATE INDEX idx_checklist_application_id    ON relocation_checklist_items(application_id);
CREATE INDEX idx_vacancies_company_id        ON vacancies(company_id);
CREATE INDEX idx_vacancies_status            ON vacancies(status);