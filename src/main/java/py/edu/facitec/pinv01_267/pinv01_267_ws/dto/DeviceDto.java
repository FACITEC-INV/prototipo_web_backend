package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class DeviceDto {
    private String id;
    @JsonAlias("rio")
    private String riverName;
    @JsonAlias("ubicacion")
    private String location;
    @JsonAlias("ultimaConexion")
    private LocalDateTime lastConnectedAt;
}
