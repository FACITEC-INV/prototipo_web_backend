package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DeviceAdminDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.EntityNotFoundException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;

@Service
@Transactional
public class DeviceAdminService extends BaseService<Device, DeviceAdminDto> {

  @Autowired
  private DeviceRepository deviceRepository;

  @Autowired
  private JwtUtil jwtUtil;

  public DeviceAdminService() {
    super(Device.class, DeviceAdminDto.class);
  }

  @Override
  protected DeviceAdminDto convertToDto(Device device) {
    DeviceAdminDto dto = super.convertToDto(device);
    dto.setId(device.getId() == null ? null : device.getId().toString());
    dto.setToken(device.getDeviceToken());
    return dto;
  }

  @Override
  protected Device convertToEntity(DeviceAdminDto dto) {
    Device device = super.convertToEntity(dto);
    device.setId(dto.getId() == null || dto.getId().isBlank()
        ? null
        : UUID.fromString(dto.getId()));
    // El token lo decide el servicio: nunca se acepta el que envía el cliente.
    device.setDeviceToken(null);
    return device;
  }

  public DeviceAdminDto save(DeviceAdminDto dispositivoDto) {
    boolean isNew = dispositivoDto.getId() == null || dispositivoDto.getId().isBlank();
    Device entity = convertToEntity(dispositivoDto);

    if (!isNew) {
      entity.setDeviceToken(getById(UUID.fromString(dispositivoDto.getId())).getDeviceToken());
    }

    Device saved = deviceRepository.save(entity);

    if (isNew) {
      saved.setDeviceToken(jwtUtil.generateDeviceToken(saved.getId()));
      saved = deviceRepository.save(saved);
    }

    return convertToDto(saved);
  }

  public List<DeviceAdminDto> findAll() {
    List<Device> devices = deviceRepository.findAll();
    return devices.stream().map(this::convertToDto).collect(Collectors.toList());
  }

  public DeviceAdminDto getById(String id) {
    UUID deviceId = UUID.fromString(id);
    return convertToDto(getById(deviceId));
  }

  public List<DeviceAdminDto> search(String term) {
    List<Device> devices = deviceRepository.findByRiverNameContainingIgnoreCase(term);
    return devices.stream().map(this::convertToDto).collect(Collectors.toList());
  }

  Device getById(UUID deviceId) {
    Device device = deviceRepository.findById(deviceId)
        .orElseThrow(() -> new EntityNotFoundException("Dispositivo no registrado"));
    return device;
  }

  /** Carga el device bloqueando su fila hasta el fin de la transacción actual. */
  public Device getByIdForUpdate(UUID deviceId) {
    return deviceRepository.findByIdForUpdate(deviceId)
        .orElseThrow(() -> new EntityNotFoundException("Dispositivo no registrado"));
  }

  public boolean exists(UUID deviceId) {
    return deviceRepository.existsById(deviceId);
  }

  /** Emite una nueva credencial y reemplaza la persistida. Solo la usa el refresh. */
  public String rotateDeviceToken(UUID deviceId) {
    Device device = getById(deviceId);
    String newToken = jwtUtil.generateDeviceToken(deviceId);
    device.setDeviceToken(newToken);
    deviceRepository.save(device);
    return newToken;
  }

  // TODO: Enviar el id al device para la primera conexión

  public void updateLastConnection(Device device) {
    device.setLastConnectedAt(LocalDateTime.now());
    deviceRepository.save(device);
  }

  public boolean delete(String id) {
    try {
      UUID deviceId = UUID.fromString(id);
      deviceRepository.deleteById(deviceId);
      return true;
    } catch (Exception e) {
      throw new Error("Error al elimanar dispositivo - id:" + id);
    }
  }

  Device getByLocation(String location) {
    Device device = deviceRepository.findFirstByLocation(location)
        .orElseThrow(() -> new EntityNotFoundException("Dispositivo no registrado"));
    return device;
  }
}
