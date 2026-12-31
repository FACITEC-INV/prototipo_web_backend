package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.ReadingRepository;

@Service
@RequiredArgsConstructor
public class PartialReadingWriter {
  private final DeviceAdminService devices;
  private final ReadingRepository readings;
  private final EntityManager entity;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public boolean write(UUID deviceId, UUID batchId, UUID id, ReadingDto dto) {
    var device = devices.getByIdForUpdate(deviceId);
    var previous = readings.findByDeviceIdAndSourceId(deviceId, id);
    if (previous.isPresent()) return sameValues(previous.get(), dto);
    // Existing measurements without source IDs cannot be safely reidentified.
    if (readings.existsByDeviceIdAndBatchIdAndSourceIdIsNull(deviceId, batchId)) {
      throw new BadRequestException("UNTRACKED_BATCH_CONFLICT");
    }
    Reading reading = new Reading();
    reading.setDevice(device);
    reading.setBatchId(batchId);
    reading.setSourceId(id);
    reading.setMeasuredAt(dto.getMeasuredAt());
    reading.setPh(dto.getPh());
    reading.setDO(dto.getDO());
    reading.setEc(dto.getEc());
    reading.setTds(dto.getTds());
    reading.setTurb(dto.getTurb());
    reading.setTemp(dto.getTemp());
    entity.persist(reading);
    entity.flush();
    return true;
  }

  private static boolean sameValues(Reading stored, ReadingDto incoming) {
    return Objects.equals(stored.getMeasuredAt(), incoming.getMeasuredAt())
        && Objects.equals(stored.getPh(), incoming.getPh())
        && Objects.equals(stored.getDO(), incoming.getDO())
        && Objects.equals(stored.getEc(), incoming.getEc())
        && Objects.equals(stored.getTds(), incoming.getTds())
        && Objects.equals(stored.getTurb(), incoming.getTurb())
        && Objects.equals(stored.getTemp(), incoming.getTemp());
  }
}
