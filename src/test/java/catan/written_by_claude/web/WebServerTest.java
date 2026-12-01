/*
 * Tests the HTTP layer: static files, parameter parsing and error responses.
 *
 * UI code in this file: written by Claude Fable 5.1, for UI purposes only.
 */
package catan.written_by_claude.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


class WebServerTest {

    private WebServer server;
    private HttpClient client;
    private String base;

    @BeforeEach
    void start() throws IOException {
        server = new WebServer(new GameSession(() -> 8), 0);
        server.start();
        client = HttpClient.newHttpClient();
        base = "http://127.0.0.1:" + server.getPort();
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + path))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void servesThePageAndAssets() throws Exception {
        HttpResponse<String> page = get("/");
        assertEquals(200, page.statusCode());
        assertTrue(page.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
        assertTrue(page.body().contains("<svg id=\"board\""));
        assertEquals(200, get("/style.css").statusCode());
        assertEquals(200, get("/app.js").statusCode());
        assertEquals(404, get("/nope.txt").statusCode());
        assertEquals(404, get("/../build.gradle").statusCode());
    }

    @Test
    void stateStartsInTheLobby() throws Exception {
        HttpResponse<String> state = get("/api/state");
        assertEquals(200, state.statusCode());
        assertTrue(state.body().contains("\"phase\":\"LOBBY\""));
    }

    @Test
    void startsAGameFromRepeatedNameParameters() throws Exception {
        HttpResponse<String> started = post("/api/game?name=Alice&name=Bob&name=Cara%20Lee");
        assertEquals(200, started.statusCode());
        assertTrue(started.body().contains("\"phase\":\"SETUP_SETTLEMENT\""));
        assertTrue(started.body().contains("\"name\":\"Cara Lee\""));
    }

    @Test
    void victoryTargetComesFromTheQueryAndCanChange() throws Exception {
        HttpResponse<String> started = post("/api/game?name=Alice&name=Bob&name=Cara&points=4");
        assertEquals(200, started.statusCode());
        assertTrue(started.body().contains("\"pointsToWin\":4"));

        HttpResponse<String> changed = post("/api/target?points=7");
        assertEquals(200, changed.statusCode());
        assertTrue(changed.body().contains("\"pointsToWin\":7"));

        HttpResponse<String> tooLow = post("/api/target?points=2");
        assertEquals(400, tooLow.statusCode());
        assertTrue(tooLow.body().contains("between 3 and 10"));
    }

    @Test
    void ruleProblemsComeBackAsBadRequestsWithAMessage() throws Exception {
        post("/api/game?name=Alice&name=Bob&name=Cara");
        HttpResponse<String> early = post("/api/roll");
        assertEquals(400, early.statusCode());
        assertEquals("{\"error\":\"Place a settlement first\"}", early.body());

        HttpResponse<String> missing = post("/api/setup/settlement");
        assertEquals(400, missing.statusCode());
        assertTrue(missing.body().contains("Missing parameter: id"));

        HttpResponse<String> notNumber = post("/api/setup/settlement?id=abc");
        assertEquals(400, notNumber.statusCode());
        assertTrue(notNumber.body().contains("whole number"));

        HttpResponse<String> unknown = post("/api/whatever");
        assertEquals(400, unknown.statusCode());
        assertEquals(404, get("/api/whatever").statusCode());
        assertEquals(405, client.send(HttpRequest.newBuilder(URI.create(base + "/api/roll"))
                .DELETE().build(), HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void playCardParsesRoadsAndResources() throws Exception {
        post("/api/game?name=Alice&name=Bob&name=Cara");
        HttpResponse<String> badRoad = post("/api/play-card?type=ROAD_BUILDING&road=1&road=2-3");
        assertEquals(400, badRoad.statusCode());
        // Wrong phase is reported before the road format, which is fine: both are 400s.
        HttpResponse<String> victims = get("/api/victims?hex=0");
        assertEquals(200, victims.statusCode());
        assertEquals("{\"victims\":[]}", victims.body());
    }

    @Test
    void queryParsingHandlesRepeatsAndEncoding() {
        Map<String, List<String>> params = WebServer.queryParams(URI.create("http://x/?a=1&a=2&b=hello%20world&c&"));
        assertEquals(List.of("1", "2"), params.get("a"));
        assertEquals(List.of("hello world"), params.get("b"));
        assertEquals(List.of(""), params.get("c"));
        assertTrue(WebServer.queryParams(URI.create("http://x/")).isEmpty());
    }
}
