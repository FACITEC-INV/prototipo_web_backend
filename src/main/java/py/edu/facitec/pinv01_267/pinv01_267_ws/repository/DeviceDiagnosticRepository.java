package py.edu.facitec.pinv01_267.pinv01_267_ws.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

import py.edu.facitec.pinv01_267.pinv01_267_ws.model.DeviceDiagnostic;

public interface DeviceDiagnosticRepository extends JpaRepository<DeviceDiagnostic, Long> {
  Optional<DeviceDiagnostic> findByDevice_IdAndQualityEventId(UUID deviceId, UUID qualityEventId);
}
