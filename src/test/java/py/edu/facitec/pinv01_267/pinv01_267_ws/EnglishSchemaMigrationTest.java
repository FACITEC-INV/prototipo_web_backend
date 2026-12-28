package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** The actual versioned SQL runs against populated, isolated legacy schemas. */
@EnabledIfSystemProperty(named = "contract.integration", matches = "true")
class EnglishSchemaMigrationTest {
  private Connection connect() throws Exception {
    return DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55439/water_language_test",
        "water_test", "local_test_only");
  }
  private String migration() throws Exception {
    return Files.readString(Path.of("db/migrations/V20261228__english_schema.sql"));
  }
  private String createLegacy(Connection connection) throws Exception {
    String schema = "migration_" + UUID.randomUUID().toString().replace("-", "");
    try (Statement statement = connection.createStatement()) {
      statement.execute("CREATE SCHEMA " + schema);
      statement.execute("SET search_path TO " + schema);
      statement.execute(Files.readString(Path.of("src/test/resources/db/legacy-schema.sql")));
    }
    return schema;
  }
  private void drop(String schema) throws Exception {
    try (Connection connection = connect(); Statement statement = connection.createStatement()) {
      statement.execute("DROP SCHEMA " + schema + " CASCADE");
    }
  }
  private List<List<Object>> rows(Connection connection, String query) throws Exception {
    try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(query)) {
      List<List<Object>> rows = new ArrayList<>();
      while (result.next()) {
        List<Object> row = new ArrayList<>();
        for (int i = 1; i <= result.getMetaData().getColumnCount(); i++) row.add(result.getObject(i));
        rows.add(row);
      }
      return rows;
    }
  }

  private void validateMigratedSchemaWithActualModels(String schema) {
    var registry = new org.hibernate.boot.registry.StandardServiceRegistryBuilder()
        .applySetting("hibernate.connection.url", "jdbc:postgresql://127.0.0.1:55439/water_language_test?currentSchema=" + schema)
        .applySetting("hibernate.connection.username", "water_test")
        .applySetting("hibernate.connection.password", "local_test_only")
        .applySetting("hibernate.default_schema", schema)
        .applySetting("hibernate.hbm2ddl.auto", "validate")
        .applySetting("hibernate.physical_naming_strategy", "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy")
        .build();
    try {
      var metadata = new org.hibernate.boot.MetadataSources(registry)
          .addAnnotatedClass(py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device.class)
          .addAnnotatedClass(py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading.class)
          .addAnnotatedClass(py.edu.facitec.pinv01_267.pinv01_267_ws.model.Subscription.class)
          .addAnnotatedClass(py.edu.facitec.pinv01_267.pinv01_267_ws.model.DeviceDiagnostic.class)
          .addAnnotatedClass(py.edu.facitec.pinv01_267.pinv01_267_ws.model.User.class)
          .buildMetadata();
      try (var factory = metadata.buildSessionFactory(); var session = factory.openSession()) {
        var reading = session.find(py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading.class, 7L);
        assertThat(reading.getDO()).isEqualTo(8.2d);
        assertThat(reading.getTemp()).isNull();
        assertThat(reading.getDevice().getRiverName()).isEqualTo("Existing River");
      }
    } finally {
      org.hibernate.boot.registry.StandardServiceRegistryBuilder.destroy(registry);
    }
  }

  @Test void populatedSchemaIsRenamedWithoutChangingRowsRelationsOrSequences() throws Exception {
    String schema = null;
    try (Connection connection = connect(); Statement statement = connection.createStatement()) {
      schema = createLegacy(connection);
      var devices = rows(connection, "SELECT * FROM dispositivos");
      var readings = rows(connection, "SELECT * FROM lecturas");
      var subscriptions = rows(connection, "SELECT * FROM suscripciones");
      var diagnostics = rows(connection, "SELECT * FROM diagnosticos");
      statement.execute(migration());
      assertThat(rows(connection, "SELECT * FROM devices")).isEqualTo(devices);
      assertThat(rows(connection, "SELECT * FROM readings")).isEqualTo(readings);
      assertThat(rows(connection, "SELECT * FROM subscriptions")).isEqualTo(subscriptions);
      assertThat(rows(connection, "SELECT * FROM device_diagnostics")).isEqualTo(diagnostics);
      assertThat(rows(connection, "SELECT \"do\",ec,tds,turb,temp FROM readings").getFirst())
          .containsExactly(8.2d,350d,175d,0d,null);
      assertThat(rows(connection, "SELECT last_value FROM readings_seq").getFirst()).containsExactly(101L);
      assertThat(rows(connection, "SELECT nextval('readings_seq')").getFirst()).containsExactly(151L);
      assertThat(rows(connection, "SELECT count(*) FROM readings r JOIN devices d ON r.device_id=d.id").getFirst()).containsExactly(1L);
      assertThat(rows(connection, "SELECT indexname FROM pg_indexes WHERE schemaname=current_schema() AND tablename='readings'"))
          .extracting(row -> row.getFirst()).contains("idx_readings_measured_at","idx_readings_device","idx_readings_device_batch");
      statement.execute(migration());
      assertThat(rows(connection, "SELECT * FROM readings")).isEqualTo(readings);
      assertThat(rows(connection, "SELECT count(*) FROM schema_migrations").getFirst()).containsExactly(1L);
      assertThat(rows(connection, "SELECT table_name FROM information_schema.tables WHERE table_schema=current_schema()"))
          .extracting(row -> row.getFirst()).doesNotContain("dispositivos","lecturas","suscripciones","diagnosticos");
      validateMigratedSchemaWithActualModels(schema);
    } finally { if (schema != null) drop(schema); }
  }

  @Test void conflictingTablesRollbackTheWholeMigration() throws Exception {
    String schema = null;
    try (Connection connection = connect(); Statement statement = connection.createStatement()) {
      schema = createLegacy(connection);
      var original = rows(connection, "SELECT * FROM dispositivos");
      statement.execute("CREATE TABLE devices(id uuid PRIMARY KEY)");
      assertThatThrownBy(() -> statement.execute(migration())).isInstanceOf(SQLException.class);
      statement.execute("ROLLBACK");
      assertThat(rows(connection, "SELECT * FROM dispositivos")).isEqualTo(original);
      assertThat(rows(connection, "SELECT count(*) FROM lecturas").getFirst()).containsExactly(1L);
      assertThat(rows(connection, "SELECT count(*) FROM devices").getFirst()).containsExactly(0L);
    } finally { if (schema != null) drop(schema); }
  }
}
