package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import lombok.Data;

@Data
public class UserDto {
    private long id;
    private String username;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String fullName;
    private String role;
}
