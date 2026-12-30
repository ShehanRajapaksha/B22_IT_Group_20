package lk.ac.mrt.itqa.categoryautomation.support;

import groovy.json.JsonOutput;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

public final class AdminApi {
    public static final String BASE_URL = System.getenv().getOrDefault("APP_BASE_URL", "http://localhost:8080");
    public static final String CATEGORIES = "/api/admin/categories";
    public static final boolean WORKBOOK_BASELINE = "true".equalsIgnoreCase(System.getenv("WORKBOOK_BASELINE"));
    private static List<Map<String, Object>> baseline;
    private final Deque<String> fixtures = new ArrayDeque<>();
    private final Deque<Runnable> restorations = new ArrayDeque<>();
    private final String token;

    public AdminApi() {
        if (WORKBOOK_BASELINE && !"http://127.0.0.1:18080".equals(BASE_URL)) {
            throw new IllegalStateException("Workbook fixtures require the dedicated QA application on 127.0.0.1:18080");
        }
        token = given().baseUri(BASE_URL).contentType("application/json")
                .body(JsonOutput.toJson(Map.of("username", credential("ADMIN_USERNAME"), "password", credential("ADMIN_PASSWORD"))))
                .post("/api/admin/auth/login")
                .then().statusCode(200).body("success", equalTo(true))
                .body("data.token", not(blankOrNullString())).extract().path("data.token");
        if (WORKBOOK_BASELINE) {
            var current = search("");
            assertEquals("Dedicated baseline category IDs",
                    List.of(1, 2, 3, 7, 8, 9, 10, 11, 12, 13, 14, 15, 21),
                    current.stream().map(row -> ((Number) row.get("id")).intValue()).toList());
            assertEquals("Indoor", get(2).path("data.name"));
            assertEquals("Outdoor", get(3).path("data.name"));
            assertEquals("Forest", get(9).path("data.name"));
            assertEquals(List.of(8L), categoryIds("Ferns", 2L));
            if (baseline == null) {
                baseline = current;
            }
            assertEquals("Previous scenario did not restore the category baseline", baseline, current);
        }
    }

    public static String credential(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set " + key + " in the local test environment");
        }
        return value;
    }

    public RequestSpecification request() {
        return given().baseUri(BASE_URL).auth().oauth2(token).accept("application/json");
    }

    public static String unique(String prefix) {
        return prefix + UUID.randomUUID().toString().substring(0, 10 - prefix.length());
    }

    public static Map<String, Object> category(String name, Long parent) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", name);
        data.put("parentId", parent);
        return data;
    }

    public Response create(Map<String, ?> body) {
        Response response = request().contentType("application/json").body(JsonOutput.toJson(body)).post(CATEGORIES);
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            Number id = response.path("data.id");
            if (id != null) {
                track(CATEGORIES, id.longValue());
            }
        }
        return response;
    }

    public long fixture(String name, Long parent) {
        Number id = create(category(name, parent)).then().statusCode(201).extract().path("data.id");
        return id.longValue();
    }

    public long existing(String name, Long parent) {
        List<Long> ids = categoryIds(name, parent);
        assertEquals("Expected one category named " + name + " under " + parent, 1, ids.size());
        return ids.getFirst();
    }

    public long existingPlant(long category) {
        var result = request().queryParam("size", 100).get("/api/admin/plants")
                .then().statusCode(200).extract().jsonPath();
        assertEquals("Workbook baseline plant count", 1, result.getInt("data.totalElements"));
        assertEquals("Workbook plant category", category, result.getLong("data.content[0].categoryId"));
        return result.getLong("data.content[0].id");
    }

    public void temporarilyRename(long id, String original, String temporary, Long parent) {
        if (!WORKBOOK_BASELINE) {
            throw new IllegalStateException("Temporary baseline renames require workbook fixture mode");
        }
        assertEquals(original, get(id).then().statusCode(200).extract().path("data.name"));
        restorations.push(() -> {
            String current = get(id).then().statusCode(200).extract().path("data.name");
            if (!original.equals(current)) {
                update(id, original, parent).then().statusCode(200);
            }
        });
        update(id, temporary, parent).then().statusCode(200);
    }

    public long plant(long category) {
        Response response = request().contentType("application/json")
                .body(JsonOutput.toJson(Map.of("name", unique("Plant"), "categoryId", category, "price", 2.50, "quantity", 1)))
                .post("/api/admin/plants");
        Number id = response.then().statusCode(201).extract().path("data.id");
        track("/api/admin/plants", id.longValue());
        return id.longValue();
    }

    public List<Map<String, Object>> search(String value) {
        List<Map<String, Object>> matches = new ArrayList<>();
        int page = 1;
        int last;
        do {
            var result = request().queryParam("search", value).queryParam("size", 100).queryParam("page", page)
                    .get(CATEGORIES).then().statusCode(200).extract().jsonPath();
            matches.addAll(result.getList("data.content"));
            last = result.getInt("data.totalPages");
        } while (++page <= last);
        return matches;
    }

    public List<Long> categoryIds(String name, Long parent) {
        return search(name).stream().filter(row -> name.equalsIgnoreCase((String) row.get("name")))
                .filter(row -> parent == null ? row.get("parentId") == null
                        : row.get("parentId") instanceof Number number && number.longValue() == parent)
                .map(row -> ((Number) row.get("id")).longValue()).toList();
    }

    public int categoryCount() {
        return request().get(CATEGORIES).then().statusCode(200)
                .extract().jsonPath().getInt("data.totalElements");
    }

    public Response get(long id) {
        return request().get(CATEGORIES + "/{id}", id);
    }

    public Response update(long id, String name, Long parent) {
        return request().contentType("application/json").body(JsonOutput.toJson(category(name, parent))).put(CATEGORIES + "/{id}", id);
    }

    public Response delete(long id) {
        return request().delete(CATEGORIES + "/{id}", id);
    }

    public void track(String path, long id) {
        fixtures.push(path + "/" + id);
    }

    public void cleanUp() {
        AssertionError failure = null;
        while (!fixtures.isEmpty()) {
            String path = fixtures.pop();
            try {
                int status = request().delete(path).statusCode();
                assertFalse("Could not remove fixture " + path + " (HTTP " + status + ")",
                        status != 200 && status != 204 && status != 404);
            } catch (RuntimeException | AssertionError error) {
                if (failure == null) {
                    failure = new AssertionError("One or more scenario fixtures could not be removed");
                }
                failure.addSuppressed(error);
            }
        }
        while (!restorations.isEmpty()) {
            try {
                restorations.pop().run();
            } catch (RuntimeException | AssertionError error) {
                if (failure == null) {
                    failure = new AssertionError("Could not restore a scenario category");
                }
                failure.addSuppressed(error);
            }
        }
        if (WORKBOOK_BASELINE) {
            try {
                assertEquals("Scenario changed the dedicated category baseline", baseline, search(""));
            } catch (RuntimeException | AssertionError error) {
                if (failure == null) {
                    failure = new AssertionError("Could not verify the category baseline after cleanup");
                }
                failure.addSuppressed(error);
            }
        }
        try {
            request().post("/api/admin/auth/logout").then().statusCode(200);
        } catch (RuntimeException | AssertionError error) {
            if (failure == null) {
                failure = new AssertionError("Could not revoke the scenario Admin token");
            }
            failure.addSuppressed(error);
        }
        if (failure != null) {
            throw failure;
        }
    }
}
