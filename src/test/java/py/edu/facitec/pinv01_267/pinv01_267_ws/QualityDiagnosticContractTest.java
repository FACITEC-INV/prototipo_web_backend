package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DeviceDiagnosticRequestDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;

class QualityDiagnosticContractTest {
  final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

  String body() {
    return """
      {"deviceId":"%s","diagnostic":{"qualityEvent":{
       "eventId":"%s","readingId":"%s","observedAt":"2026-12-31T12:00:00Z",
       "evaluatedAt":"2026-12-31T12:00:07Z","parameter":"ph","test":"spike",
       "transition":"anomaly","value":9.5,"unit":"pH",
       "threshold":{"suspect_threshold":0.5,"fail_threshold":1.5},"flag":4}}}
      """.formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
  }

  @Test void mapsQcEventAndHardwareWithoutLosingInformation() throws Exception {
    var dto = mapper.readValue(body(), DeviceDiagnosticRequestDto.class);
    var entity = dto.toEntity();
    assertThat(entity.getQualityEventId()).isEqualTo(dto.getDiagnostic().getQualityEvent().getEventId());
    assertThat(entity.getQualityEvent()).isEqualTo(dto.getDiagnostic().getQualityEvent());
    var device = new Device(); device.setId(dto.getDeviceUuid()); entity.setDevice(device);
    assertThat(DeviceDiagnosticRequestDto.fromEntity(entity).getDiagnostic().getQualityEvent()).isEqualTo(entity.getQualityEvent());
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      assertThat(factory.getValidator().validate(dto)).isEmpty();
    }
    var hardware = mapper.readValue("""
        {"diagnostic":{"temp":{"status":"OK","value":"30 C","message":"TEMPERATURE_OK"}}}
        """, DeviceDiagnosticRequestDto.class);
    assertThat(hardware.toEntity().getTemp().getStatus()).isEqualTo("OK");
    assertThat(hardware.toEntity().getQualityEvent()).isNull();
  }

  @Test void rejectsInvalidFlagsTransitionsAndParameters() throws Exception {
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      for (String invalid : new String[]{body().replace("\"flag\":4", "\"flag\":9"),
          body().replace("\"parameter\":\"ph\"", "\"parameter\":\"disk\""),
          body().replace("\"transition\":\"anomaly\"", "\"transition\":\"recovery\"")}) {
        var dto = mapper.readValue(invalid, DeviceDiagnosticRequestDto.class);
        assertThat(factory.getValidator().validate(dto)).isNotEmpty();
      }
      var missing = mapper.readTree(body());
      ((com.fasterxml.jackson.databind.node.ObjectNode) missing.path("diagnostic").path("qualityEvent")).putNull("eventId");
      assertThat(factory.getValidator().validate(mapper.treeToValue(missing, DeviceDiagnosticRequestDto.class))).isNotEmpty();
    }
  }
}
