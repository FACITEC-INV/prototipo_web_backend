package py.edu.facitec.pinv01_267.pinv01_267_ws.model;

import java.util.UUID;
import jakarta.persistence.*;
import lombok.Data;

/** Durable outcome of one source reading, including rejected readings. */
@Data
@Entity
@Table(name = "reading_receipts", indexes = @Index(name = "idx_receipts_device_batch", columnList = "device_id,batch_id"), uniqueConstraints =
    @UniqueConstraint(name = "uq_receipt_device_reading", columnNames = {"device_id", "reading_uuid"}))
public class ReadingReceipt {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(name = "device_id", nullable = false)
  private UUID deviceId;
  @Column(name = "reading_uuid", nullable = false)
  private UUID readingUuid;
  @Column(name = "batch_id", nullable = false)
  private UUID batchId;
  @Column(nullable = false, columnDefinition = "text")
  private String payload;
  @Column(nullable = false)
  private boolean accepted;
  private String reason;
}
