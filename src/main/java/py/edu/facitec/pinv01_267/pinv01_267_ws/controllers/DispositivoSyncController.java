package py.edu.facitec.pinv01_267.pinv01_267_ws.controllers;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.jsonwebtoken.JwtException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DiagnosticoRequestDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DispositivoAdminDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.RefreshTokenRequestDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.sevices.DiagnosticoService;
import py.edu.facitec.pinv01_267.pinv01_267_ws.sevices.DispositivoAdminService;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.DeviceOwnershipVerifier;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.TokenConstants;

@RestController
@RequestMapping(path = "/api/sync")
public class DispositivoSyncController {

  @Autowired
  private DispositivoAdminService dispSer;

  @Autowired
  private DiagnosticoService diagSer;

  @Autowired
  private DeviceOwnershipVerifier verificador;

  @Autowired
  private JwtUtil jwtUtil;

  @GetMapping("/{id}")
  public ResponseEntity<ResponseDto<DispositivoAdminDto>> get(
      @PathVariable String id, Authentication authentication) {
    verificador.verify(authentication, id);
    DispositivoAdminDto result = dispSer.getById(id);
    return ResponseEntity.ok(
        ResponseDto.<DispositivoAdminDto>builder()
            .success(true)
            .response(result)
            .build());
  }

  @PostMapping("/status")
  public ResponseEntity<ResponseDto<Boolean>> setStatus(
      @RequestBody DiagnosticoRequestDto dto, Authentication authentication) {
    verificador.verify(authentication, String.valueOf(dto.getDispositivoUuid()));
    Boolean resp = diagSer.save(dto);
    return ResponseEntity.ok(
        ResponseDto.<Boolean>builder()
            .success(true)
            .response(resp)
            .build());
  }

  /**
   * Renueva el JWT de un dispositivo usando el token anterior (vigente o vencido)
   * cuya firma sea válida.
   */
  @Operation(
      summary = "Renueva el JWT de un dispositivo",
      description = "Envía el token anterior en `Authorization: Bearer <token>` y "
          + "`{\"dispositivoId\":\"<uuid>\"}` como body. El ID debe coincidir con el "
          + "subject del token y el dispositivo debe existir. Devuelve el nuevo JWT en `response`.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Nuevo JWT devuelto en `response`"),
      @ApiResponse(responseCode = "401", description = "`success=false`, `response=TOKEN_INVALID`"),
      @ApiResponse(responseCode = "403", description = "`success=false`, `response=ACCESS_DENIED`")
  })
  @PostMapping("/refresh-token")
  public ResponseEntity<ResponseDto<String>> refreshToken(
      @Parameter(description = "JWT anterior (vigente o vencido) con firma válida", required = true,
          example = "Bearer <jwt>")
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @RequestBody RefreshTokenRequestDto body) {
    try {
      if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        return invalidToken();
      }

      UUID tokenId = jwtUtil.extractDeviceId(authHeader.substring(7));
      if (body == null || body.getDispositivoId() == null) {
        return invalidToken();
      }

      UUID bodyId = UUID.fromString(body.getDispositivoId());
      if (!tokenId.equals(bodyId)) {
        throw new AccessDeniedException("El dispositivo del body no coincide con el token");
      }
      if (!dispSer.exists(bodyId)) {
        return invalidToken();
      }

      return ResponseEntity.ok(
          ResponseDto.<String>builder()
              .success(true)
              .response(dispSer.rotateDeviceToken(bodyId))
              .build());
    } catch (AccessDeniedException ex) {
      throw ex;
    } catch (JwtException | IllegalArgumentException ex) {
      return invalidToken();
    }
  }

  private ResponseEntity<ResponseDto<String>> invalidToken() {
    return ResponseEntity.status(401).body(
        ResponseDto.<String>builder()
            .success(false)
            .response(TokenConstants.TOKEN_INVALID)
            .build());
  }

}
