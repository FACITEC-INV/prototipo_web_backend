package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import lombok.Data;

@Data
public class RefreshTokenRequestDto {

  @JsonAlias("dispositivoId")

  private String deviceId;
}
