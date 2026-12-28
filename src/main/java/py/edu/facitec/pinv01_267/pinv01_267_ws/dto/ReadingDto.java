package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReadingDto {
  private Double ph;
  @JsonProperty("do")
    @JsonAlias("od")
    private Double DO;
  @JsonAlias("con")
  private Double ec;
  @JsonAlias("tsd")
  private Double tds;
  @JsonAlias("tur")
  private Double turb;
  @JsonAlias("tem")
  private Double temp;
  @JsonAlias("fecha")
  @NotNull
  private LocalDateTime measuredAt;
}
