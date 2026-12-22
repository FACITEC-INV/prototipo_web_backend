package py.edu.facitec.pinv01_267.pinv01_267_ws.sevices;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DispositivoAdminDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.EntityNotFoundException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Dispositivo;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DispositivoRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;

@Service
@Transactional
public class DispositivoAdminService extends BaseService<Dispositivo, DispositivoAdminDto> {

  @Autowired
  private DispositivoRepository disRep;

  @Autowired
  private JwtUtil jwtUtil;

  public DispositivoAdminService() {
    super(Dispositivo.class, DispositivoAdminDto.class);
  }

  @Override
  protected DispositivoAdminDto convertToDto(Dispositivo dispositivo) {
    DispositivoAdminDto dto = super.convertToDto(dispositivo);
    dto.setId(dispositivo.getId() == null ? null : dispositivo.getId().toString());
    dto.setToken(dispositivo.getDeviceToken());
    return dto;
  }

  @Override
  protected Dispositivo convertToEntity(DispositivoAdminDto dto) {
    Dispositivo dispositivo = super.convertToEntity(dto);
    dispositivo.setId(dto.getId() == null || dto.getId().isBlank()
        ? null
        : UUID.fromString(dto.getId()));
    // El token lo decide el servicio: nunca se acepta el que envía el cliente.
    dispositivo.setDeviceToken(null);
    return dispositivo;
  }

  public DispositivoAdminDto save(DispositivoAdminDto dispositivoDto) {
    boolean esAlta = dispositivoDto.getId() == null || dispositivoDto.getId().isBlank();
    Dispositivo entidad = convertToEntity(dispositivoDto);

    if (!esAlta) {
      entidad.setDeviceToken(getById(UUID.fromString(dispositivoDto.getId())).getDeviceToken());
    }

    Dispositivo saved = disRep.save(entidad);

    if (esAlta) {
      saved.setDeviceToken(jwtUtil.generateDeviceToken(saved.getId()));
      saved = disRep.save(saved);
    }

    return convertToDto(saved);
  }

  public List<DispositivoAdminDto> findAll() {
    List<Dispositivo> dispositivos = disRep.findAll();
    return dispositivos.stream().map(this::convertToDto).collect(Collectors.toList());
  }

  public DispositivoAdminDto getById(String id) {
    UUID dispositivoId = UUID.fromString(id);
    return convertToDto(getById(dispositivoId));
  }

  public List<DispositivoAdminDto> findByTem(String term) {
    List<Dispositivo> dispositivos = disRep.findByRioContainingIgnoreCase(term);
    return dispositivos.stream().map(this::convertToDto).collect(Collectors.toList());
  }

  Dispositivo getById(UUID dispositivoId) {
    Dispositivo disp = disRep.findById(dispositivoId)
        .orElseThrow(() -> new EntityNotFoundException("Dispositivo no registrado"));
    return disp;
  }

  /** Carga el dispositivo bloqueando su fila hasta el fin de la transacción actual. */
  public Dispositivo getByIdForUpdate(UUID dispositivoId) {
    return disRep.findByIdForUpdate(dispositivoId)
        .orElseThrow(() -> new EntityNotFoundException("Dispositivo no registrado"));
  }

  public boolean exists(UUID dispositivoId) {
    return disRep.existsById(dispositivoId);
  }

  /** Emite una nueva credencial y reemplaza la persistida. Solo la usa el refresh. */
  public String rotateDeviceToken(UUID dispositivoId) {
    Dispositivo dispositivo = getById(dispositivoId);
    String nuevoToken = jwtUtil.generateDeviceToken(dispositivoId);
    dispositivo.setDeviceToken(nuevoToken);
    disRep.save(dispositivo);
    return nuevoToken;
  }

  // TODO: Enviar el id al dispositivo para la primera conexión

  public void lastConectionUpdate(Dispositivo disp) {
    disp.setUltimaConexion(LocalDateTime.now());
    disRep.save(disp);
  }

  public boolean delete(String id) {
    try {
      UUID dispositivoId = UUID.fromString(id);
      disRep.deleteById(dispositivoId);
      return true;
    } catch (Exception e) {
      throw new Error("Error al elimanar dispositivo - id:" + id);
    }
  }

  Dispositivo getByUbicacion(String ubicacion) {
    Dispositivo disp = disRep.findFirstByUbicacion(ubicacion)
        .orElseThrow(() -> new EntityNotFoundException("Dispositivo no registrado"));
    return disp;
  }
}
