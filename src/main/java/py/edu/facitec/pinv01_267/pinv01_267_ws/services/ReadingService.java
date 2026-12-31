package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.ReadingRepository;

@Service
public class ReadingService extends BaseService<Reading, ReadingDto> {

  @Autowired
  private DeviceAdminService deviceService;
  @Autowired
  private ReadingRepository lecturaRepository;


  public ReadingService() {
    super(Reading.class, ReadingDto.class);
  }

  public List<ReadingAverageDto> getAverages(Integer year, Integer month, Integer day, String location) {
    Device device = deviceService.getByLocation(location);
    if (year != null && month != null && day != null) {
      return lecturaRepository.findAverageByHour(year, month, day, device.getId());
    } else if (year != null && month != null) {
      return lecturaRepository.findAverageByDay(year, month, device.getId());
    } else if (year != null) {
      return lecturaRepository.findAverageByMonth(year, device.getId());
    } else {
      throw new IllegalArgumentException("Debe enviar por lo menos el año, mes y día son opcionales");
    }
  }

}
