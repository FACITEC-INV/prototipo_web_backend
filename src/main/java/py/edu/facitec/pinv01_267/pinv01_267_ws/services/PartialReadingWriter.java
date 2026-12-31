package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.util.UUID;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.ReadingReceipt;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.ReadingReceiptRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.ReadingRepository;

@Service
@RequiredArgsConstructor
public class PartialReadingWriter {
  private final DeviceAdminService devices;
  private final ReadingReceiptRepository receipts;
  private final ReadingRepository readings;
  private final EntityManager entity;
  private final ObjectMapper mapper;

  /** Each record and its receipt commit together, independently of other records. */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public boolean write(UUID deviceId, UUID batchId, UUID id, JsonNode raw,
                       ReadingDto dto, String reason) {
    var device = devices.getByIdForUpdate(deviceId);
    var previous = receipts.findByDeviceIdAndReadingUuid(deviceId, id);
    if (previous.isPresent()) {
      try {
        // A reused UUID never overwrites an earlier reading or its receipt.
        return mapper.readTree(previous.get().getPayload()).equals(raw) && previous.get().isAccepted();
      } catch (java.io.IOException ex) {
        throw new IllegalStateException("Invalid stored receipt", ex);
      }
    }
    // Never reinsert a batch whose existing rows have no source UUID receipts.
    if (!receipts.existsByDeviceIdAndBatchId(deviceId, batchId)
        && readings.countByDeviceIdAndBatchId(deviceId, batchId) > 0) {
      throw new BadRequestException("UNTRACKED_BATCH_CONFLICT");
    }
    if (reason == null) {
      Reading reading = new Reading();
      reading.setDevice(device);
      reading.setBatchId(batchId);
      reading.setMeasuredAt(dto.getMeasuredAt());
      reading.setPh(dto.getPh());
      reading.setDO(dto.getDO());
      reading.setEc(dto.getEc());
      reading.setTds(dto.getTds());
      reading.setTurb(dto.getTurb());
      reading.setTemp(dto.getTemp());
      entity.persist(reading);
    }
    ReadingReceipt receipt = new ReadingReceipt();
    receipt.setDeviceId(deviceId);
    receipt.setReadingUuid(id);
    receipt.setBatchId(batchId);
    receipt.setPayload(raw.toString());
    receipt.setAccepted(reason == null);
    receipt.setReason(reason);
    entity.persist(receipt);
    entity.flush();
    return reason == null;
  }
}
