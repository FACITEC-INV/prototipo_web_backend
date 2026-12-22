package py.edu.facitec.pinv01_267.pinv01_267_ws.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Dispositivo;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DispositivoRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;

/**
 * Migración única: los dispositivos creados antes del JWT no tienen token
 * persistido. Como las actualizaciones no lo generan, se completa al arrancar
 * solo para las filas que lo tienen nulo; nunca rota un token existente.
 */
@Component
public class DeviceTokenBackfillRunner implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(DeviceTokenBackfillRunner.class);

  @Autowired
  private DispositivoRepository disRep;

  @Autowired
  private JwtUtil jwtUtil;

  @Override
  public void run(ApplicationArguments args) {
    List<Dispositivo> sinToken = disRep.findByDeviceTokenIsNull();
    if (sinToken.isEmpty()) {
      return;
    }

    sinToken.forEach(dispositivo ->
        dispositivo.setDeviceToken(jwtUtil.generateDeviceToken(dispositivo.getId())));
    disRep.saveAll(sinToken);
    log.info("Backfill de JWT: se generó el token de {} dispositivo(s) preexistente(s)",
        sinToken.size());
  }
}
