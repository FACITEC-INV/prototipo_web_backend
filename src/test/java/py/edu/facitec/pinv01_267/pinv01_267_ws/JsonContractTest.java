package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.*;
import py.edu.facitec.pinv01_267.pinv01_267_ws.config.ModelMapperConfig;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading;

class JsonContractTest {
  private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

  @Test void englishAbbreviationsAndNullSurviveMapping() throws Exception {
    ReadingDto dto = mapper.readValue("""
        {"ph":7.1,"do":0,"ec":350,"tds":175,"turb":null,"temp":24,"measuredAt":"2026-12-28T10:00:00"}
        """, ReadingDto.class);
    Reading entity = new ModelMapperConfig().modelMapper().map(dto, Reading.class);
    assertThat(entity.getDO()).isZero();
    assertThat(entity.getTurb()).isNull();
    var json = mapper.readTree(mapper.writeValueAsString(dto));
    assertThat(json.get("do").doubleValue()).isZero();
    assertThat(json.has("DO")).isFalse();
    assertThat(json.has("od")).isFalse();
    assertThat(json.get("turb").isNull()).isTrue();
  }

  @Test void oldReadingFieldsAreAccepted() throws Exception {
    var dto = mapper.readValue("""
        {"dispositivoId":"device","loteId":"batch","lecturas":[
        {"od":8,"con":350,"tsd":175,"tur":0,"tem":24,"fecha":"2026-12-28T10:00:00"}]}
        """, ReadingBatchRequest.class);
    assertThat(dto.getDeviceId()).isEqualTo("device");
    assertThat(dto.getReadings().getFirst().getDO()).isEqualTo(8);
    assertThat(dto.getReadings().getFirst().getTurb()).isZero();
  }

  @Test void canonicalEnvelopeKeepsLegacyCompatibility() throws Exception {
    var success = mapper.valueToTree(ResponseDto.<Integer>builder().success(true).response(0).build());
    assertThat(success.get("data").intValue()).isZero();
    assertThat(success.get("response").intValue()).isZero();
    var error = mapper.valueToTree(ResponseDto.<String>builder().success(false).response("INVALID_REQUEST").build());
    assertThat(error.get("data").isNull()).isTrue();
    assertThat(error.get("error").get("code").asText()).isEqualTo("INVALID_REQUEST");
  }
}
