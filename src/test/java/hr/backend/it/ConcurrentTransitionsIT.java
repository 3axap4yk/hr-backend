package hr.backend.it;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Реальная конкурентность: два HTTP-запроса одновременно пытаются принять одну
 * и ту же кандидатуру. Ожидается, что ровно один получит 200 (accepted),
 * второй — 409 (недопустимый переход), и в БД останется ровно одна запись
 * истории accepted для этой кандидатуры.
 *
 * Требует: свежая БД + запущенное приложение.
 */
class ConcurrentTransitionsIT extends BaseIT {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @Test
    void twoConcurrentAccepts_onlyOneSucceeds() throws Exception {
        long vacancyId = createVacancy("C1", unique("ConcVac"));
        long candidateId = createCandidate(unique("ConcCand"));
        long appId = propose(vacancyId, candidateId);

        CountDownLatch start = new CountDownLatch(1);
        Callable<HttpResponse<String>> task = () -> {
            start.await(5, TimeUnit.SECONDS);
            return post("/api/applications/" + appId + "/accept", "company", "C1", "");
        };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<HttpResponse<String>> f1 = pool.submit(task);
            Future<HttpResponse<String>> f2 = pool.submit(task);
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            statuses.add(f1.get(10, TimeUnit.SECONDS).statusCode());
            statuses.add(f2.get(10, TimeUnit.SECONDS).statusCode());

            long okCount = statuses.stream().filter(s -> s == 200).count();
            long conflictCount = statuses.stream().filter(s -> s == 409).count();
            assertEquals(1, okCount, "ровно один запрос должен получить 200, статусы: " + statuses);
            assertEquals(1, conflictCount, "ровно один запрос должен получить 409, статусы: " + statuses);
        } finally {
            pool.shutdownNow();
        }

        // история должна содержать ровно одну запись accepted
        var historyResp = get("/api/applications/" + appId + "/history", "recruiter", null);
        assertEquals(200, historyResp.statusCode());
        var arr = MAPPER.readTree(historyResp.body());
        long acceptedEvents = 0;
        for (var item : arr) {
            if ("accepted".equals(item.get("toStatus").asText())) acceptedEvents++;
        }
        assertEquals(1, acceptedEvents, "в истории должна быть ровно одна запись accepted");
    }

    @Test
    void twoConcurrentProposals_onlyOneCreated() throws Exception {
        long vacancyId = createVacancy("C1", unique("ConcPropVac"));
        long candidateId = createCandidate(unique("ConcPropCand"));

        CountDownLatch start = new CountDownLatch(1);
        Callable<HttpResponse<String>> task = () -> {
            start.await(5, TimeUnit.SECONDS);
            return post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null,
                    "{\"candidateId\":" + candidateId + "}");
        };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<HttpResponse<String>> f1 = pool.submit(task);
            Future<HttpResponse<String>> f2 = pool.submit(task);
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            statuses.add(f1.get(10, TimeUnit.SECONDS).statusCode());
            statuses.add(f2.get(10, TimeUnit.SECONDS).statusCode());

            long okCount = statuses.stream().filter(s -> s == 201).count();
            long conflictCount = statuses.stream().filter(s -> s == 409).count();
            assertEquals(1, okCount, "ровно одно предложение должно быть создано: " + statuses);
            assertEquals(1, conflictCount, "ровно одно предложение должно получить 409: " + statuses);
        } finally {
            pool.shutdownNow();
        }
    }
}