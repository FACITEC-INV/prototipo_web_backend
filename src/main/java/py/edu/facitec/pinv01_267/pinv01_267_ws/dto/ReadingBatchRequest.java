package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

import lombok.Data;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Data
public class ReadingBatchRequest {

  @JsonAlias("dispositivoId")

  private String deviceId;
  @JsonAlias("loteId")
  private String batchId;
  @JsonAlias("lecturas")
  @NotEmpty
  private List<@Valid @NotNull ReadingDto> readings;

}
