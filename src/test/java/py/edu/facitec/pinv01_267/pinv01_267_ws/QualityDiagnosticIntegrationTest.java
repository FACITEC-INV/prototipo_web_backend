package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.assertThat;
import java.net.URI;
import java.net.http.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;

@ActiveProfiles("contract")
@EnabledIfSystemProperty(named = "quality.integration", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class QualityDiagnosticIntegrationTest {
  @LocalServerPort int port;
  @Autowired ObjectMapper mapper;
  @Autowired DeviceRepository devices;
  @Autowired JwtUtil jwt;
  @Autowired JdbcTemplate jdbc;
  Device device;
  String token;

  @BeforeEach void prepare() {
    device = new Device();
    device.setRiverName("QC diagnostic test"); device.setLocation("qc-"+UUID.randomUUID());
    device.setSyncIntervalMinutes(2); device = devices.saveAndFlush(device);
    token = jwt.generateDeviceToken(device.getId());
  }

  ObjectNode body() {
    var body = mapper.createObjectNode().put("deviceId", device.getId().toString());
    var event = body.putObject("diagnostic").putObject("qualityEvent");
    event.put("eventId", UUID.randomUUID().toString()).put("readingId", UUID.randomUUID().toString())
      .put("observedAt", "2026-12-31T12:00:00Z").put("evaluatedAt", "2026-12-31T12:00:07Z")
      .put("parameter", "ph").put("test", "spike").put("transition", "anomaly")
      .put("value", 9.5).put("unit", "pH").put("flag", 4);
    event.putObject("threshold").put("suspect_threshold", .5).put("fail_threshold", 1.5);
    return body;
  }

  HttpResponse<String> post(ObjectNode body, String token) throws Exception {
    var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/sync/status"))
        .header("Content-Type", "application/json");
    if (token != null) request.header("Authorization", "Bearer "+token);
    return HttpClient.newHttpClient().send(request.POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString());
  }
  int count() {
    return jdbc.queryForObject("SELECT count(*) FROM device_diagnostics WHERE device_id=?", Integer.class, device.getId());
  }
  void ack(HttpResponse<String> response) throws Exception {
    assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    var envelope = mapper.readTree(response.body());
    assertThat(envelope.path("success").asBoolean()).isTrue();
    assertThat(envelope.path("data").asBoolean()).isTrue();
  }

  @Test void persistsRetriesAndRecoveryWithoutDuplicates() throws Exception {
    var body = body(); ack(post(body, token)); ack(post(body, token));
    assertThat(count()).isEqualTo(1);
    var stored = mapper.readTree(jdbc.queryForObject("SELECT quality_event::text FROM device_diagnostics WHERE device_id=?", String.class, device.getId()));
    assertThat(stored.path("parameter").asText()).isEqualTo("ph");
    assertThat(stored.path("flag").asInt()).isEqualTo(4);
    assertThat(stored.path("threshold").path("fail_threshold").asDouble()).isEqualTo(1.5);
    var event = (ObjectNode) body.path("diagnostic").path("qualityEvent");
    event.put("eventId", UUID.randomUUID().toString()).put("transition", "recovery").put("flag", 1).put("value", 7);
    ack(post(body, token)); assertThat(count()).isEqualTo(2);
  }

  @Test void invalidEventsMissingAuthAndOtherDeviceAreRejected() throws Exception {
    var body = body();
    assertThat(post(body, null).statusCode()).isEqualTo(401);
    body.put("deviceId", UUID.randomUUID().toString());
    assertThat(post(body, token).statusCode()).isEqualTo(403);
    body.put("deviceId", device.getId().toString());
    ((ObjectNode) body.path("diagnostic").path("qualityEvent")).put("flag", 9);
    assertThat(post(body, token).statusCode()).isEqualTo(400);
    assertThat(count()).isZero();
  }

  @Test void conflictingEventIdNeverOverwrites() throws Exception {
    var body = body(); ack(post(body, token));
    ((ObjectNode) body.path("diagnostic").path("qualityEvent")).put("value", 12);
    var response = post(body, token);
    assertThat(mapper.readTree(response.body()).path("success").asBoolean()).isFalse();
    assertThat(count()).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT (quality_event->>'value')::float FROM device_diagnostics WHERE device_id=?", Double.class, device.getId())).isEqualTo(9.5);
  }

  @Test void concurrentRetriesPersistOnlyOneRow() throws Exception {
    var body = body();
    try (var executor = Executors.newFixedThreadPool(2)) {
      var a = CompletableFuture.supplyAsync(() -> { try { return post(body, token); } catch(Exception e) { throw new RuntimeException(e); } }, executor);
      var b = CompletableFuture.supplyAsync(() -> { try { return post(body, token); } catch(Exception e) { throw new RuntimeException(e); } }, executor);
      ack(a.get()); ack(b.get()); assertThat(count()).isEqualTo(1);
    }
  }

  @Test void legacyHardwareDiagnosticsStillPersist() throws Exception {
    var body = mapper.createObjectNode().put("deviceId", device.getId().toString());
    body.putObject("diagnostic").putObject("temp").put("status", "OK").put("value", "30 C").put("message", "TEMPERATURE_OK");
    ack(post(body, token));
    assertThat(jdbc.queryForObject("SELECT temp_status FROM device_diagnostics WHERE device_id=?", String.class, device.getId())).isEqualTo("OK");
    assertThat(jdbc.queryForObject("SELECT quality_event IS NULL FROM device_diagnostics WHERE device_id=?", Boolean.class, device.getId())).isTrue();
  }

  @Test void realRaspberrySenderUsesTheSameEndpointAndKeepsOriginals() throws Exception {
    var pi = Path.of(System.getProperty("quality.pi", "D:/workspace_py/proyecto_sensores/prototipo_raspberry"));
    var context = Files.createTempFile("qc-diagnostic-context-", ".json");
    var output = Files.createTempFile("qc-diagnostic-output-", ".txt");
    try {
      var config = mapper.createObjectNode().put("base_url", "http://127.0.0.1:"+port+"/api")
          .put("device_id", device.getId().toString()).put("device_token", token);
      Files.writeString(context, config.toString());
      var builder = new ProcessBuilder(pi.resolve(".venv/Scripts/python.exe").toString(), "-B",
          pi.resolve("tests/live_quality_diagnostics.py").toString(), context.toString())
          .redirectErrorStream(true).redirectOutput(output.toFile());
      builder.environment().put("PYTHONIOENCODING", "utf-8");
      var process = builder.start();
      boolean finished = process.waitFor(30, TimeUnit.SECONDS);
      if (!finished) process.destroyForcibly();
      assertThat(finished).as("Python timed out").isTrue();
      assertThat(process.exitValue()).as(Files.readString(output)).isZero();
      assertThat(count()).isEqualTo(2);
      assertThat(jdbc.queryForList("SELECT quality_event->>'transition' FROM device_diagnostics WHERE device_id=? ORDER BY id", String.class, device.getId()))
          .containsExactly("anomaly", "recovery");
      assertThat(jdbc.queryForObject("SELECT count(*) FROM readings WHERE device_id=?", Integer.class, device.getId())).isZero();
    } finally {
      Files.deleteIfExists(context); Files.deleteIfExists(output);
    }
  }
}
