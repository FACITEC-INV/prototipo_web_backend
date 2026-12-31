package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.assertThat;
import java.net.URI;
import java.net.http.*;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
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
@EnabledIfSystemProperty(named = "partial.integration", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:postgresql://127.0.0.1:55447/water_partial_test"})
class PartialReadingIntegrationTest {
  @LocalServerPort int port;
  @Autowired ObjectMapper mapper;
  @Autowired DeviceRepository devices;
  @Autowired JwtUtil jwt;
  @Autowired JdbcTemplate jdbc;
  Device device;
  String token;

  @BeforeEach void prepare() {
    device = new Device();
    device.setRiverName("Partial acceptance test");
    device.setLocation("test-" + UUID.randomUUID());
    device.setSyncIntervalMinutes(2);
    device = devices.saveAndFlush(device);
    token = jwt.generateDeviceToken(device.getId());
  }

  ObjectNode row() {
    return mapper.createObjectNode().put("id", UUID.randomUUID().toString())
        .put("measuredAt", "2026-12-31T12:00:00").put("ph", 7).put("turb", 1);
  }
  ObjectNode batch(ObjectNode... rows) {
    var body = mapper.createObjectNode()
        .put("deviceId", device.getId().toString()).put("batchId", UUID.randomUUID().toString());
    var array = body.putArray("readings");
    for (var row : rows) array.add(row);
    return body;
  }
  HttpResponse<String> post(ObjectNode body, String auth, String endpoint) throws Exception {
    var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/readings/" + endpoint))
        .header("Content-Type", "application/json");
    if (auth != null) request.header("Authorization", "Bearer " + auth);
    return HttpClient.newHttpClient().send(request.POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString());
  }
  JsonNode post(ObjectNode body) throws Exception {
    var response = post(body, token, "add");
    assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    var envelope = mapper.readTree(response.body());
    assertThat(envelope.path("success").asBoolean()).isTrue();
    assertThat(envelope.has("response")).isFalse();
    return envelope.get("data");
  }
  int count() {
    return jdbc.queryForObject("SELECT count(*) FROM readings WHERE device_id=?", Integer.class, device.getId());
  }

  @Test void mixedBatchReturnsOnlyRejectedAndRetryNeverDuplicates() throws Exception {
    var good = row(); var bad = row().putNull("measuredAt"); var good2 = row();
    var body = batch(good, bad, good2);
    var first = post(body);
    assertThat(first.get("rejectedIds").size()).isEqualTo(1);
    assertThat(first.get("rejectedIds").get(0).asText()).isEqualTo(bad.get("id").asText());
    assertThat(first.has("acceptedIds")).isFalse();
    assertThat(count()).isEqualTo(2);
    assertThat(post(body)).isEqualTo(first);
    assertThat(count()).isEqualTo(2);
    assertThat(jdbc.queryForObject("SELECT to_regclass('reading_receipts') IS NULL", Boolean.class)).isTrue();
    assertThat(post(batch(row())).get("rejectedIds").isEmpty()).isTrue();
    assertThat(count()).isEqualTo(3);
  }

  @Test void badFieldDoesNotPreventOtherRowsAndAllRejectedIsStillAnAck() throws Exception {
    var badDate = row().put("measuredAt", "not-a-date");
    var badNumber = row().put("ph", "bad");
    assertThat(post(batch(badDate, row(), badNumber)).get("rejectedIds").size()).isEqualTo(2);
    assertThat(count()).isEqualTo(1);
    assertThat(post(batch(row().putNull("measuredAt"))).get("rejectedIds").size()).isEqualTo(1);
    assertThat(count()).isEqualTo(1);
  }

  @Test void identityConflictNeverOverwrites() throws Exception {
    var original = row(); var body = batch(original);
    post(body);
    original.put("ph", 8);
    assertThat(post(body).get("rejectedIds").size()).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT ph FROM readings WHERE device_id=?", Double.class, device.getId())).isEqualTo(7);
    assertThat(count()).isEqualTo(1);
  }

  @Test void missingDuplicateIdentityOrMissingAuthNeverConfirms() throws Exception {
    var value = row();
    assertThat(post(batch(value, value.deepCopy()), token, "add").statusCode()).isEqualTo(400);
    value.remove("id");
    assertThat(post(batch(value), token, "add").statusCode()).isEqualTo(400);
    assertThat(post(batch(row()), null, "add").statusCode()).isEqualTo(401);
    assertThat(count()).isZero();
  }

  @Test void sqlConstraintRejectsOnlyItsRow() throws Exception {
    jdbc.execute("ALTER TABLE readings ADD CONSTRAINT partial_test_turb CHECK (turb >= 0)");
    try {
      var bad = row().put("turb", -1); var body = batch(row(), bad, row());
      var result = post(body);
      assertThat(result.get("rejectedIds").size()).isEqualTo(1);
      assertThat(count()).isEqualTo(2);
      assertThat(post(body)).isEqualTo(result);
      assertThat(count()).isEqualTo(2);
    } finally {
      jdbc.execute("ALTER TABLE readings DROP CONSTRAINT partial_test_turb");
    }
  }

  @Test void originalPathHasOnlyTheRejectedRecordContract() throws Exception {
    var good = row();
    var result = post(batch(good));
    assertThat(result.get("rejectedIds").isEmpty()).isTrue();
    assertThat(result.has("protocolVersion")).isFalse();
    assertThat(count()).isEqualTo(1);
    var missingId = row(); missingId.remove("id");
    var response = post(batch(missingId), token, "add");
    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(count()).isEqualTo(1);
    assertThat(post(batch(row()), token, "add-partial").statusCode()).isEqualTo(404);
  }

  @Test void raspberryAppliesRejectedOnlyAckAndContinuesAfterAckLoss() throws Exception {
    jdbc.execute("ALTER TABLE readings ADD CONSTRAINT partial_test_turb CHECK (turb >= 0)");
    java.nio.file.Path output = java.nio.file.Files.createTempDirectory("partial-pi-integration-");
    try {
      var pi = java.nio.file.Path.of(System.getProperty("partial.pi", "D:/workspace_py/proyecto_sensores/prototipo_raspberry"));
      var builder = new ProcessBuilder(pi.resolve(".venv/Scripts/python.exe").toString(), "-B",
          pi.resolve("tests/live_partial_sync.py").toString());
      builder.directory(output.toFile());
      builder.environment().put("PARTIAL_TEST_API", "http://127.0.0.1:" + port + "/api");
      builder.environment().put("PARTIAL_TEST_DEVICE", device.getId().toString());
      builder.environment().put("PARTIAL_TEST_TOKEN", token);
      builder.environment().put("PYTHONIOENCODING", "utf-8");
      var logfile = output.resolve("client.log");
      var process = builder.redirectErrorStream(true).redirectOutput(logfile.toFile()).start();
      boolean done = process.waitFor(45, java.util.concurrent.TimeUnit.SECONDS);
      if (!done) process.destroyForcibly().waitFor();
      assertThat(done).isTrue();
      assertThat(process.exitValue()).as(java.nio.file.Files.readString(logfile)).isZero();
      assertThat(count()).isEqualTo(3);
      assertThat(jdbc.queryForObject("SELECT count(*) FROM readings WHERE device_id=? AND source_id IS NOT NULL", Integer.class, device.getId())).isEqualTo(3);
    } finally {
      jdbc.execute("ALTER TABLE readings DROP CONSTRAINT partial_test_turb");
    }
  }

  @Test void concurrentRetransmissionsDoNotDuplicateReadings() throws Exception {
    var body = batch(row(), row());
    var first = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
      try { return post(body); } catch (Exception ex) { throw new RuntimeException(ex); }
    });
    var second = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
      try { return post(body); } catch (Exception ex) { throw new RuntimeException(ex); }
    });
    assertThat(first.get(15, java.util.concurrent.TimeUnit.SECONDS).get("rejectedIds").isEmpty()).isTrue();
    assertThat(second.get(15, java.util.concurrent.TimeUnit.SECONDS).get("rejectedIds").isEmpty()).isTrue();
    assertThat(count()).isEqualTo(2);
  }

  @Test void migrationPreservesExistingReadingsAndEnforcesSourceIdentity() throws Exception {
    String schema = "source_migration_" + UUID.randomUUID().toString().replace("-", "");
    try (var connection = java.sql.DriverManager.getConnection(
        "jdbc:postgresql://127.0.0.1:55447/water_partial_test", "water_test", "local_test_only");
         var sql = connection.createStatement()) {
      sql.execute("CREATE SCHEMA " + schema);
      try {
        sql.execute("SET search_path TO " + schema);
        sql.execute("CREATE TABLE readings(id bigint PRIMARY KEY, device_id uuid, ph double precision, measured_at timestamp)");
        sql.execute("INSERT INTO readings VALUES(1,'00000000-0000-0000-0000-000000000001',7.25,'2026-12-31 12:00:00.123456')");
        String migration = java.nio.file.Files.readString(java.nio.file.Path.of("db/migrations/20261231_reading_source_id.sql"));
        sql.execute(migration);
        sql.execute(migration); // Reapplying the migration changes no measurements.
        try (var rows = sql.executeQuery("SELECT id,ph,measured_at,source_id FROM readings")) {
          assertThat(rows.next()).isTrue();
          assertThat(rows.getLong(1)).isEqualTo(1);
          assertThat(rows.getDouble(2)).isEqualTo(7.25);
          assertThat(rows.getTimestamp(3).toLocalDateTime()).isEqualTo(java.time.LocalDateTime.parse("2026-12-31T12:00:00.123456"));
          assertThat(rows.getObject(4)).isNull();
          assertThat(rows.next()).isFalse();
        }
        sql.execute("UPDATE readings SET source_id='00000000-0000-0000-0000-000000000002'");
        var error = Assertions.assertThrows(java.sql.SQLException.class, () -> sql.execute(
            "INSERT INTO readings(id,device_id,source_id) VALUES(2,'00000000-0000-0000-0000-000000000001','00000000-0000-0000-0000-000000000002')"));
        assertThat(error.getSQLState()).isEqualTo("23505");
      } finally {
        sql.execute("DROP SCHEMA " + schema + " CASCADE");
      }
    }
  }
}
