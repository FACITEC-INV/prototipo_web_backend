package py.edu.facitec.pinv01_267.pinv01_267_ws.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Reading;

public interface ReadingRepository extends JpaRepository<Reading, Long> {

  Optional<Reading> findByDeviceIdAndSourceId(UUID deviceId, UUID sourceId);
  boolean existsByDeviceIdAndBatchIdAndSourceIdIsNull(UUID deviceId, UUID batchId);

  @Query("SELECT COUNT(l) FROM Reading l " +
          "WHERE l.device.id = :deviceId AND l.batchId = :batchId")
  long countByDeviceIdAndBatchId(
      @Param("deviceId") UUID deviceId,
      @Param("batchId") UUID batchId
  );

  @Modifying(flushAutomatically = true)
  @Query("DELETE FROM Reading l " +
          "WHERE l.device.id = :deviceId AND l.batchId = :batchId")
  int deleteByDeviceIdAndBatchId(
      @Param("deviceId") UUID deviceId,
      @Param("batchId") UUID batchId
  );
  // Averages by hour
  @Query("SELECT new py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto(" +
          "YEAR(l.measuredAt), MONTH(l.measuredAt), DAY(l.measuredAt), HOUR(l.measuredAt), " +
          "AVG(l.ph), AVG(l.DO), AVG(l.ec), AVG(l.tds), AVG(l.turb), AVG(l.temp)) " +
          "FROM Reading l " +
          "WHERE YEAR(l.measuredAt) = :year AND MONTH(l.measuredAt) = :month AND DAY(l.measuredAt) = :day " +
          "AND l.device.id = :deviceId " +
          "GROUP BY YEAR(l.measuredAt), MONTH(l.measuredAt), DAY(l.measuredAt), HOUR(l.measuredAt) " +
          "ORDER BY YEAR(l.measuredAt), MONTH(l.measuredAt), DAY(l.measuredAt), HOUR(l.measuredAt)")
  List<ReadingAverageDto> findAverageByHour(
      @Param("year") int year,
      @Param("month") int month,
      @Param("day") int day,
      @Param("deviceId") UUID deviceId
  );

  // Averages by day
  @Query("SELECT new py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto(" +
          "YEAR(l.measuredAt), MONTH(l.measuredAt), DAY(l.measuredAt), " +
          "AVG(l.ph), AVG(l.DO), AVG(l.ec), AVG(l.tds), AVG(l.turb), AVG(l.temp)) " +
          "FROM Reading l " +
          "WHERE YEAR(l.measuredAt) = :year AND MONTH(l.measuredAt) = :month " +
          "AND l.device.id = :deviceId " +
          "GROUP BY YEAR(l.measuredAt), MONTH(l.measuredAt), DAY(l.measuredAt) " +
          "ORDER BY YEAR(l.measuredAt), MONTH(l.measuredAt), DAY(l.measuredAt)")
  List<ReadingAverageDto> findAverageByDay(
      @Param("year") int year,
      @Param("month") int month,
      @Param("deviceId") UUID deviceId
  );

  // Averages by month
  @Query("SELECT new py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto(" +
          "YEAR(l.measuredAt), MONTH(l.measuredAt), " +
          "AVG(l.ph), AVG(l.DO), AVG(l.ec), AVG(l.tds), AVG(l.turb), AVG(l.temp)) " +
          "FROM Reading l " +
          "WHERE YEAR(l.measuredAt) = :year " +
          "AND l.device.id = :deviceId " +
          "GROUP BY YEAR(l.measuredAt), MONTH(l.measuredAt) " +
          "ORDER BY YEAR(l.measuredAt), MONTH(l.measuredAt)")
  List<ReadingAverageDto> findAverageByMonth(
      @Param("year") int year,
      @Param("deviceId") UUID deviceId
  );
}
