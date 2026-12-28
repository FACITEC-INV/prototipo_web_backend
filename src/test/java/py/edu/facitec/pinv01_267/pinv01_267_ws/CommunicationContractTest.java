package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.assertThat;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.ReadingRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceDiagnosticRepository;

/** Real HTTP round trip: bilingual Raspberry parser, PostgreSQL and frontend stores. */
@ActiveProfiles("contract")
@EnabledIfSystemProperty(named = "contract.integration", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CommunicationContractTest {
  @LocalServerPort int port;
  @Autowired ReadingRepository readings;
  @Autowired DeviceDiagnosticRepository diagnostics;
  @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

  @Test
  void persistedTablesAndColumnsUseEnglishNames() {
    var tables = jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema=current_schema()", String.class);
    assertThat(tables).contains("devices", "readings", "subscriptions", "device_diagnostics")
        .doesNotContain("dispositivos", "lecturas", "suscripciones", "diagnosticos");
    var columns = jdbc.queryForList("SELECT column_name FROM information_schema.columns WHERE table_schema=current_schema() AND table_name='readings'", String.class);
    assertThat(columns).contains("device_id", "batch_id", "measured_at", "ph", "do", "ec", "tds", "turb", "temp")
        .doesNotContain("dispositivo_id", "lote_id", "fecha", "od", "con", "tsd", "tur", "tem");
  }

  @Test
  void pythonAndFrontendCommunicateWithRealServer() throws Exception {
    Path pi = Path.of(System.getProperty("contract.pi", "D:/workspace_py/proyecto_sensores/prototipo_raspberry"));
    Path frontend = Path.of(System.getProperty("contract.frontend", "D:/workspace_web/prototipo_web_frontend"));
    Path context = Files.createTempFile("water-contract-", ".json");
    try {
      ProcessBuilder python = new ProcessBuilder(pi.resolve(".venv/Scripts/python.exe").toString(),
          pi.resolve("tests/live_communication.py").toString());
      python.directory(pi.toFile());
      python.environment().put("CONTRACT_API", "http://127.0.0.1:" + port + "/api");
      python.environment().put("CONTRACT_CONTEXT", context.toString());
      python.environment().put("PYTHONIOENCODING", "utf-8");
      run(python);
      assertThat(readings.count()).isEqualTo(4);
      assertThat(diagnostics.count()).isEqualTo(1);
      ProcessBuilder node = new ProcessBuilder("node",
          "--loader", "./tests/resolve-loader.mjs", "tests/live-communication.mjs");
      node.directory(frontend.toFile());
      node.environment().put("CONTRACT_CONTEXT", context.toString());
      run(node);
    } finally {
      Files.deleteIfExists(context);
    }
  }

  private void run(ProcessBuilder builder) throws Exception {
    Path output = Files.createTempFile("water-contract-output-", ".log");
    try {
      Process process = builder.redirectErrorStream(true).redirectOutput(output.toFile()).start();
      boolean ended = process.waitFor(90, TimeUnit.SECONDS);
      if (!ended) process.destroyForcibly().waitFor();
      String log = Files.readString(output);
      System.out.println(log);
      assertThat(ended).as("External client completed").isTrue();
      assertThat(process.exitValue()).as(log).isZero();
    } finally {
      Files.deleteIfExists(output);
    }
  }
}
