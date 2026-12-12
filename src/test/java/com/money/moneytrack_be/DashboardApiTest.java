package com.money.moneytrack_be;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** End-to-end tests of the dashboard API over HTTP, including security rules. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DashboardApiTest {

    @Value("${local.server.port}")
    int port;

    final HttpClient http = HttpClient.newHttpClient();
    String user;
    String admin;

    @BeforeEach
    void setUp() throws Exception {
        user = register("register");
        admin = register("register-admin");
    }

    @Test
    void newUserSeesDefaultTemplateThenOwnLayoutThenDefaultAgain() throws Exception {
        var initial = call("GET", "/api/dashboard/me", user, null);
        assertThat(initial.statusCode()).isEqualTo(200);
        assertThat((String) read(initial, "$.source")).isEqualTo("DEFAULT");
        assertThat(codes(initial)).containsExactly("SUMMARY_CARDS", "EXPENSE_PIE", "RECENT_TRANSACTIONS");

        String layout = """
                {"widgets":[
                  {"widgetCode":"BALANCE_LINE","width":"FULL","months":12,"title":"  Số dư  "},
                  {"widgetCode":"EXPENSE_PIE","width":"HALF","months":12}
                ]}""";
        assertThat(call("PUT", "/api/dashboard/me", user, layout).statusCode()).isEqualTo(200);
        // saving twice must replace, not append
        assertThat(call("PUT", "/api/dashboard/me", user, layout).statusCode()).isEqualTo(200);

        var saved = call("GET", "/api/dashboard/me", user, null);
        assertThat((String) read(saved, "$.source")).isEqualTo("CUSTOM");
        assertThat(codes(saved)).containsExactly("BALANCE_LINE", "EXPENSE_PIE");
        assertThat((String) read(saved, "$.widgets[0].title")).isEqualTo("Số dư");
        assertThat((Integer) read(saved, "$.widgets[0].months")).isEqualTo(12);
        assertThat((Object) read(saved, "$.widgets[1].months")).isNull();

        var reset = call("DELETE", "/api/dashboard/me", user, null);
        assertThat((String) read(reset, "$.source")).isEqualTo("DEFAULT");
    }

    @Test
    void userMaySaveAnEmptyDashboardButNotAnInvalidOne() throws Exception {
        var empty = call("PUT", "/api/dashboard/me", user, "{\"widgets\":[]}");
        assertThat(empty.statusCode()).isEqualTo(200);
        assertThat((String) read(call("GET", "/api/dashboard/me", user, null), "$.source")).isEqualTo("CUSTOM");

        assertThat(put("{\"widgetCode\":\"NOPE\",\"width\":\"FULL\"}")).isEqualTo(400);
        assertThat(put("{\"widgetCode\":\"BALANCE_LINE\",\"width\":\"FULL\",\"months\":7}")).isEqualTo(400);
        assertThat(put("{\"widgetCode\":\"EXPENSE_PIE\"}")).isEqualTo(400);
        String tooMany = String.join(",", java.util.Collections.nCopies(13,
                "{\"widgetCode\":\"EXPENSE_PIE\",\"width\":\"HALF\"}"));
        assertThat(put(tooMany)).isEqualTo(400);
    }

    @Test
    void normalUserCannotUseAdminEndpoints() throws Exception {
        assertThat(call("GET", "/api/admin/dashboard-templates", user, null).statusCode()).isEqualTo(403);
        assertThat(call("GET", "/api/admin/widget-types", user, null).statusCode()).isEqualTo(403);
    }

    @Test
    void adminManagesTemplatesAndDefaultIsProtected() throws Exception {
        var created = call("POST", "/api/admin/dashboard-templates", admin,
                "{\"name\":\"Mới\",\"widgets\":[{\"widgetCode\":\"INCOME_PIE\",\"width\":\"FULL\"}]}");
        assertThat(created.statusCode()).isEqualTo(201);
        int id = read(created, "$.id");

        var all = call("GET", "/api/admin/dashboard-templates", admin, null);
        int oldDefault = read(all, "$[0].id");
        assertThat(call("DELETE", "/api/admin/dashboard-templates/" + oldDefault, admin, null).statusCode())
                .isEqualTo(400);

        assertThat(call("PUT", "/api/admin/dashboard-templates/" + id + "/default", admin, null).statusCode())
                .isEqualTo(200);
        assertThat(codes(call("GET", "/api/dashboard/me", user, null))).containsExactly("INCOME_PIE");
        assertThat(call("PATCH", "/api/admin/dashboard-templates/" + id + "/active", admin, "{\"active\":false}")
                .statusCode()).isEqualTo(400);

        var updated = call("PUT", "/api/admin/dashboard-templates/" + id, admin,
                "{\"name\":\"Mới\",\"widgets\":[{\"widgetCode\":\"TOP_CATEGORIES\",\"width\":\"HALF\"}]}");
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(codes(call("GET", "/api/dashboard/me", user, null))).containsExactly("TOP_CATEGORIES");

        assertThat(call("DELETE", "/api/admin/dashboard-templates/" + oldDefault, admin, null).statusCode())
                .isEqualTo(204);
    }

    @Test
    void disabledWidgetIsFlaggedForSavedLayoutsAndRemovedFromTemplates() throws Exception {
        put("{\"widgetCode\":\"EXPENSE_PIE\",\"width\":\"HALF\"}");
        var disabled = call("PUT", "/api/admin/widget-types/EXPENSE_PIE", admin,
                "{\"name\":\"Pie\",\"defaultWidth\":\"HALF\",\"active\":false}");
        assertThat(disabled.statusCode()).isEqualTo(200);

        assertThat((Boolean) read(call("GET", "/api/dashboard/me", user, null), "$.widgets[0].available")).isFalse();
        var templates = call("GET", "/api/dashboard/templates", user, null);
        List<String> templateCodes = read(templates, "$[*].widgets[*].widgetCode");
        assertThat(templateCodes).isNotEmpty().doesNotContain("EXPENSE_PIE");
    }

    @Test
    void statisticsEndpointsRespond() throws Exception {
        List<Object> trend = read(call("GET", "/api/statistics/trend?month=3&year=2026&months=6", user, null), "$");
        assertThat(trend).hasSize(6);
        List<Object> days = read(call("GET", "/api/statistics/daily-expense?month=4&year=2026", user, null), "$");
        assertThat(days).hasSize(30);
        assertThat(call("GET", "/api/statistics/income-by-category", user, null).statusCode()).isEqualTo(200);
    }

    @Test
    void adminOverviewCoversRequestedMonthsAndIsAdminOnly() throws Exception {
        assertThat(call("GET", "/api/admin/overview", user, null).statusCode()).isEqualTo(403);
        var response = call("GET", "/api/admin/overview?months=6", admin, null);
        assertThat(response.statusCode()).isEqualTo(200);
        List<Object> months = read(response, "$.monthlyActivity");
        assertThat(months).hasSize(6);
        int newUsers = read(response, "$.newUsersThisMonth");
        assertThat(newUsers).isGreaterThanOrEqualTo(2);
        List<Object> recent = read(response, "$.recentUsers");
        assertThat(recent).isNotEmpty().hasSizeLessThanOrEqualTo(5);
    }

    private int put(String widgets) throws Exception {
        return call("PUT", "/api/dashboard/me", user, "{\"widgets\":[" + widgets + "]}").statusCode();
    }

    /** Creates an account through the given auth endpoint and returns its token. */
    private String register(String path) throws Exception {
        String body = "{\"name\":\"T\",\"password\":\"secret123\",\"email\":\"" + UUID.randomUUID() + "@x.com\"}";
        assertThat(call("POST", "/api/auth/" + path, null, body).statusCode()).isEqualTo(201);
        return read(call("POST", "/api/auth/login", null, body), "$.token");
    }

    private HttpResponse<String> call(String method, String path, String token, String body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static <T> T read(HttpResponse<String> response, String path) {
        return JsonPath.read(response.body(), path);
    }

    private static List<String> codes(HttpResponse<String> response) {
        return read(response, "$.widgets[*].widgetCode");
    }
}
