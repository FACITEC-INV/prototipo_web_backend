package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import lombok.Data;

@Data
public class SubscriptionDto {
  @JsonAlias("nombre")
  private String name;
  @JsonAlias("organizacion")
  private String organization;
  @JsonAlias("correo")
  private String email;
}
