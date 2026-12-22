package py.edu.facitec.pinv01_267.pinv01_267_ws.util;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Compara el dispositivo autenticado por el JWT con el dispositivo al que apunta
 * cada petición. Cualquier diferencia se traduce en HTTP 403.
 */
@Component
public class DeviceOwnershipVerifier {

  public void verify(Authentication authentication, String dispositivoId) {
    if (authentication == null || authentication.getAuthorities().stream()
        .noneMatch(authority -> TokenConstants.ROLE_DEVICE.equals(authority.getAuthority()))) {
      throw new AccessDeniedException("La petición no está autenticada como dispositivo");
    }

    UUID autenticado = toUuid(authentication.getPrincipal(), "dispositivo autenticado");
    UUID solicitado = toUuid(dispositivoId, "dispositivo de la petición");

    if (!autenticado.equals(solicitado)) {
      throw new AccessDeniedException("El dispositivo autenticado no coincide con el dispositivo solicitado");
    }
  }

  private UUID toUuid(Object valor, String origen) {
    try {
      return UUID.fromString(String.valueOf(valor));
    } catch (IllegalArgumentException | NullPointerException e) {
      throw new AccessDeniedException("Identificador inválido para " + origen);
    }
  }
}
