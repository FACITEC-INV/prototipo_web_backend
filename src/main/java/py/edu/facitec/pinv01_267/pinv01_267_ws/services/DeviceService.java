package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DeviceDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceRepository;

@Service
@Transactional
public class DeviceService extends BaseService<Device, DeviceDto> {

  @Autowired
  private DeviceRepository deviceRepository;

  public DeviceService() {
    super(Device.class, DeviceDto.class);
  }

  public List<DeviceDto> findAll() {
    List<Device> devices = deviceRepository.findAll();
    return devices.stream()
        .map(this::convertToDto)
        .collect(Collectors.toList());
  }

}
