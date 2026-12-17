package hr.backend.it;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicLong;

abstract class BaseIT {

    protected static final String BASE_URL = "http://localhost:8080";
    protected static final HttpClient CLIENT = HttpClient.newHttpClient();
    protected static final ObjectMapper MAPPER = new ObjectMapper();

    private static final AtomicLong SEQ = new AtomicLong(System.currentTimeMillis());

    protected static HttpResponse<String> get(String path, String role, String companyId) throws Exception {
        var builder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .GET();
        if (role != null) builder.header("X-Role", role);
        if (companyId != null) builder.header("X-Company-Id", companyId);
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected static HttpResponse<String> post(String path, String role, String companyId, String body) throws Exception {
        var builder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (role != null) builder.header("X-Role", role);
        if (companyId != null) builder.header("X-Company-Id", companyId);
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    /** Создаёт вакансию через API, возвращает vacancyId. */
    protected static long createVacancy(String companyId, String title) throws Exception {
        String body = """
                {"title":"%s","specialization":"Java","minExperienceYears":3,"salaryBudgetMax":200000}
                """.formatted(title);
        var response = post("/api/vacancies", "company", companyId, body);
        if (response.statusCode() != 201) {
            throw new AssertionError("createVacancy failed: " + response.statusCode() + " " + response.body());
        }
        return MAPPER.readTree(response.body()).get("vacancyId").asLong();
    }

    /** Создаёт кандидата через API, возвращает candidateId. */
    protected static long createCandidate(String name) throws Exception {
        String body = """
                {"name":"%s","specialization":"Java","experienceYears":3,"salaryExpectation":100000}
                """.formatted(name);
        var response = post("/api/candidates", "recruiter", null, body);
        if (response.statusCode() != 201) {
            throw new AssertionError("createCandidate failed: " + response.statusCode() + " " + response.body());
        }
        return MAPPER.readTree(response.body()).get("candidateId").asLong();
    }

    /** Создаёт кандидатуру (предложение) через API, возвращает applicationId. */
    protected static long propose(long vacancyId, long candidateId) throws Exception {
        String body = "{\"candidateId\":" + candidateId + "}";
        var response = post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null, body);
        if (response.statusCode() != 201) {
            throw new AssertionError("propose failed: " + response.statusCode() + " " + response.body());
        }
        return MAPPER.readTree(response.body()).get("applicationId").asLong();
    }

    /** Уникальное имя для тестовых данных (чтобы не конфликтовать между тестами). */
    protected static String unique(String prefix) {
        return prefix + "-" + SEQ.incrementAndGet();
    }
}