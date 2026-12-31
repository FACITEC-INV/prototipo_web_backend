package py.edu.facitec.pinv01_267.pinv01_267_ws.model;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

@Data
@Entity
@Table(
  name = "readings",
  uniqueConstraints = @UniqueConstraint(name = "uq_readings_device_source", columnNames = {"device_id", "source_id"}),
  indexes = {
    @Index(name = "idx_readings_measured_at", columnList = "measured_at"),
    @Index(name = "idx_readings_device", columnList = "device_id"),
    @Index(name = "idx_readings_device_batch", columnList = "device_id, batch_id")
  }
)
public class Reading {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "readings_seq")
  @SequenceGenerator(name = "readings_seq", sequenceName = "readings_seq", allocationSize = 50)
  private long id;
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(nullable = false)
  private Device device;

  private UUID batchId;

  @Column(name = "source_id")
  private UUID sourceId;

  private Double ph;
  @Column(name = "\"do\"")
  private Double DO;
  private Double ec;
  private Double tds;
  private Double turb;
  private Double temp;
  private LocalDateTime measuredAt;

}
