package py.edu.facitec.pinv01_267.pinv01_267_ws.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.ReadingReceipt;

public interface ReadingReceiptRepository extends JpaRepository<ReadingReceipt, Long> {
  Optional<ReadingReceipt> findByDeviceIdAndReadingUuid(UUID deviceId, UUID readingUuid);
  boolean existsByDeviceIdAndBatchId(UUID deviceId, UUID batchId);
}
