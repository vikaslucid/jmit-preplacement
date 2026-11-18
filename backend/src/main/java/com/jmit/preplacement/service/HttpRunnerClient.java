package com.jmit.preplacement.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Calls the runner container over the private "sandbox" network (RUNNER_URL, default http://runner:9000). */
@Component
public class HttpRunnerClient implements RunnerClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json;
    private final String url;

    public HttpRunnerClient(ObjectMapper json, @Value("${runner.url:http://runner:9000}") String url) {
        this.json = json;
        this.url = url;
    }

    @Override
    public Report run(String language, String code, List<Case> tests, int timeLimitSeconds) {
        try {
            String body = json.writeValueAsString(Map.of("language", language, "code", code,
                    "timeLimitSeconds", timeLimitSeconds,
                    "tests", tests.stream().map(c -> Map.of("input", c.input(), "expected", c.expected())).toList()));
            HttpResponse<String> res = http.send(HttpRequest.newBuilder(URI.create(url + "/run"))
                    .timeout(Duration.ofSeconds(120)).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() == 503) {
                throw ApiException.tooManyRequests("Many students are running code right now. Try again in a few seconds.");
            }
            if (res.statusCode() != 200) {
                throw unavailable();
            }
            JsonNode n = json.readTree(res.body());
            if (n.has("error")) {
                throw ApiException.badRequest(n.get("error").asText());
            }
            if (n.hasNonNull("compileError")) {
                return new Report(n.get("compileError").asText(), List.of());
            }
            List<Outcome> out = new ArrayList<>();
            for (JsonNode r : n.get("results")) {
                out.add(new Outcome(r.get("status").asText(), r.get("ms").asInt(), r.path("output").asText(""),
                        r.path("error").asText("")));
            }
            return new Report(null, out);
        } catch (ApiException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (Exception e) {
            throw unavailable();
        }
    }

    private static ApiException unavailable() {
        return new ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "The code runner is not available right now. Please try again later.");
    }
}
