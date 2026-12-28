package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class ResponseDto <T>{

  private boolean success;
  private T response;

  /** Canonical payload; response is retained during the client migration. */
  public T getData() {
    return success ? response : null;
  }

  public ApiError getError() {
    return success ? null : new ApiError(String.valueOf(response));
  }

  public record ApiError(String code) {}

}
