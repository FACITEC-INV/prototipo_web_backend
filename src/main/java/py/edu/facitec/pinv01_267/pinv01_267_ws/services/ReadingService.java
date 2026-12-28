package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingBatchRequest;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.ReadingRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.ReadingBatchConstants;

@Service
public class ReadingService extends BaseService<Reading, ReadingDto> {

  @PersistenceContext
  EntityManager entity;
  @Autowired
  private DeviceAdminService deviceService;
  @Autowired
  private ReadingRepository lecturaRepository;

  public ReadingService() {
    super(Reading.class, ReadingDto.class);
  }

  // TODO: enviar la measuredAt de la última lectura para sincronización

  @Transactional
  public String addService(ReadingBatchRequest request) {
    if (request == null || request.getBatchId() == null || request.getBatchId().isBlank()
        || request.getReadings() == null || request.getReadings().isEmpty()) {
      throw new BadRequestException(ReadingBatchConstants.INVALID_BATCH);
    }

    UUID batchId;
    UUID deviceId;
    try {
      batchId = UUID.fromString(request.getBatchId());
      deviceId = UUID.fromString(request.getDeviceId());
    } catch (IllegalArgumentException | NullPointerException e) {
      throw new BadRequestException(ReadingBatchConstants.INVALID_BATCH);
    }

    Device device = deviceService.getByIdForUpdate(deviceId);
    long existingCount = lecturaRepository.countByDeviceIdAndBatchId(deviceId, batchId);
    String status = ReadingBatchConstants.BATCH_STORED;

    if (existingCount > 0) {
      if (existingCount == request.getReadings().size()) {
        deviceService.updateLastConnection(device);
        return status;
      }
      lecturaRepository.deleteByDeviceIdAndBatchId(deviceId, batchId);
      status = ReadingBatchConstants.BATCH_UPDATED;
    }

    int BATCH_SIZE = 50;
    int iteration = 0;
    for (ReadingDto readingDto : request.getReadings()) {
      Reading reading = convertToEntity(readingDto);
      reading.setDevice(device);
      reading.setBatchId(batchId);
      entity.persist(reading);
      iteration++;
      if (iteration % BATCH_SIZE == 0) {
        entity.flush();
        entity.clear();
      }
    }

    entity.flush();
    entity.clear();
    deviceService.updateLastConnection(device);
    return status;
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
