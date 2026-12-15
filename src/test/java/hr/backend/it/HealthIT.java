package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HealthIT extends BaseIT {

    @Test
    void healthReturns200() throws Exception {
        var response = get("/health", null, null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\""));
        assertTrue(response.body().contains("ok"));
    }
}