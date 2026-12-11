INSERT INTO companies (company_id, name) VALUES
                                             ('C1', 'Компания «Альфа»'),
                                             ('C2', 'Компания «Бета»');

INSERT INTO vacancies (company_id, title, specialization, min_experience_years, salary_budget_max, status) VALUES
                                                                                                               ('C1', 'Java-разработчик', 'Java', 3, 200000, 'open'),
                                                                                                               ('C2', 'QA-инженер',       'QA',   2, 150000, 'open');

INSERT INTO candidates (name, specialization, experience_years, salary_expectation) VALUES
                                                                                        ('Иван',  'Java', 4, 180000),
                                                                                        ('Анна',  'Java', 1, 190000),
                                                                                        ('Олег',  'QA',   1, 230000);