package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.assertThat;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;

@ActiveProfiles("contract")
@EnabledIfSystemProperty(named="partial.evidence", matches="true")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT, properties={
  "spring.datasource.url=jdbc:postgresql://127.0.0.1:55447/water_partial_test"})
class PartialBatchEvidenceTest {
  @LocalServerPort int port;
  @Autowired DeviceRepository devices;
  @Autowired JwtUtil jwt;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;

  @Test void mixedRejectedAndFollowingBatchesProceedAndRetriesDoNotDuplicate() throws Exception {
    var pi = Path.of(System.getProperty("partial.pi", "D:/workspace_py/proyecto_sensores/prototipo_raspberry"));
    var script = Path.of(System.getProperty("partial.script", "D:/workspace_py/proyecto_sensores/experimento_terminal_fisica/partial_batch_validation/partial_batch_experiment.py"));
    var output = Path.of(System.getProperty("partial.output"));
    assertThat(Files.exists(output)).as("Use a fresh output directory").isFalse();
    var device = new Device(); device.setRiverName("Isolated partial batch evidence");
    device.setLocation("partial-evidence-"+UUID.randomUUID()); device.setSyncIntervalMinutes(2);
    device = devices.saveAndFlush(device);
    jdbc.execute("ALTER TABLE readings ADD CONSTRAINT evidence_turb_nonnegative CHECK(turb >= 0)");
    try {
      var python = pi.resolve(".venv/Scripts/python.exe");
      if (!Files.exists(python)) python = pi.resolve(".venv/bin/python");
      var process = new ProcessBuilder(python.toString(), "-B", script.toString(),
          "--terminal-path", pi.toString(), "--output", output.toString());
      process.directory(output.getParent().toFile());
      process.environment().put("PARTIAL_TEST_API", "http://127.0.0.1:"+port+"/api");
      process.environment().put("PARTIAL_TEST_DEVICE", device.getId().toString());
      process.environment().put("PARTIAL_TEST_TOKEN", jwt.generateDeviceToken(device.getId()));
      process.environment().put("PYTHONIOENCODING", "utf-8");
      var logfile = output.resolveSibling(output.getFileName()+"-client.txt");
      var child = process.redirectErrorStream(true).redirectOutput(logfile.toFile()).start();
      boolean done = child.waitFor(180, TimeUnit.SECONDS);
      if (!done) child.destroyForcibly().waitFor();
      assertThat(done).as("Experiment timed out").isTrue();
      assertThat(child.exitValue()).as(Files.readString(logfile)).isZero();
      var local = mapper.readTree(output.resolve("summary.json").toFile());
      var columns = new String[]{"ph", "do", "ec", "tds", "turb", "temp"};
      var remote = jdbc.queryForList("SELECT source_id::text AS reading_id,batch_id::text AS batch_id,measured_at,ph,\"do\",ec,tds,turb,temp FROM readings WHERE device_id=? ORDER BY measured_at,id", device.getId());
      assertThat(local.path("local_readings").asInt()).isEqualTo(2000);
      assertThat(local.path("unique_batches").asInt()).isEqualTo(20);
      assertThat(remote).hasSize(local.path("sent").asInt()).hasSize(1748);
      var ids = new HashSet<String>();
      var lines = Files.readAllLines(output.resolve("local_final.csv"));
      var headers = Arrays.asList(lines.getFirst().split(","));
      var localRows = new HashMap<String,String[]>();
      for (var line : lines.stream().skip(1).toList()) {
        var parts = line.split(","); localRows.put(parts[0], parts);
      }
      var csv = new StringBuilder("reading_id,batch_id,measured_at,ph,do,ec,tds,turb,temp\n");
      for (var row : remote) {
        String id = row.get("reading_id").toString();
        assertThat(ids.add(id)).as("Duplicate source UUID").isTrue();
        var source = localRows.get(id);
        assertThat(source).isNotNull();
        assertThat(source[headers.indexOf("is_sent")]).isEqualTo("True");
        assertThat(source[headers.indexOf("is_corrupt")]).isEqualTo("False");
        assertThat(row.get("batch_id").toString()).isEqualTo(source[1]);
        assertThat(((java.sql.Timestamp)row.get("measured_at")).toLocalDateTime())
            .isEqualTo(java.time.LocalDateTime.parse(source[2]));
        csv.append(id).append(',').append(row.get("batch_id")).append(',')
            .append(((java.sql.Timestamp)row.get("measured_at")).toLocalDateTime());
        for (var column : columns) {
          assertThat(((Number)row.get(column)).doubleValue()).isEqualTo(Double.parseDouble(source[headers.indexOf(column)]));
          csv.append(',').append(row.get(column));
        }
        csv.append('\n');
      }
      Files.writeString(output.resolve("remote_readings.csv"), csv);
      var summary = (com.fasterxml.jackson.databind.node.ObjectNode)local;
      summary.put("server_database_verification", "Passed: all accepted UUIDs, values, times and batch IDs match PostgreSQL; no duplicates");
      summary.put("remote_readings", remote.size()); summary.put("duplicate_remote_source_ids", 0);
      mapper.writerWithDefaultPrettyPrinter().writeValue(output.resolve("summary.json").toFile(), summary);
    } finally {
      jdbc.execute("ALTER TABLE readings DROP CONSTRAINT evidence_turb_nonnegative");
    }
  }
}
