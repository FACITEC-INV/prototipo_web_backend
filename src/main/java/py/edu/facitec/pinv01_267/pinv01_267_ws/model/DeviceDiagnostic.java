package py.edu.facitec.pinv01_267.pinv01_267_ws.model;

import java.time.LocalDateTime;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "device_diagnostics")
public class DeviceDiagnostic {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "device_diagnostics_seq")
  @SequenceGenerator(name = "device_diagnostics_seq", sequenceName = "device_diagnostics_seq", allocationSize = 1)
  private long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(nullable = false)
  private Device device;

  @Column(nullable = false)
  private LocalDateTime measuredAt;

  @Embedded
  @AttributeOverrides({
      @AttributeOverride(name = "status", column = @Column(name = "temp_status")),
      @AttributeOverride(name = "value", column = @Column(name = "temp_value")),
      @AttributeOverride(name = "message", column = @Column(name = "temp_message"))
  })
  private DiagnosticItem temp;

  @Embedded
  @AttributeOverrides({
      @AttributeOverride(name = "status", column = @Column(name = "disk_status")),
      @AttributeOverride(name = "value", column = @Column(name = "disk_value")),
      @AttributeOverride(name = "message", column = @Column(name = "disk_message"))
  })
  private DiagnosticItem disk;

  @Embedded
  @AttributeOverrides({
      @AttributeOverride(name = "status", column = @Column(name = "power_status")),
      @AttributeOverride(name = "value", column = @Column(name = "power_value")),
      @AttributeOverride(name = "message", column = @Column(name = "power_message"))
  })
  private DiagnosticItem power;

  @Embedded
  @AttributeOverrides({
      @AttributeOverride(name = "status", column = @Column(name = "arduino_status")),
      @AttributeOverride(name = "value", column = @Column(name = "arduino_value")),
      @AttributeOverride(name = "message", column = @Column(name = "arduino_message"))
  })
  private DiagnosticItem arduino;

  @PrePersist
  protected void onCreate() {
    this.measuredAt = LocalDateTime.now();
  }

  @Data
  @Embeddable
  public static class DiagnosticItem {
    private String status;
    private String value;
    private String message;
  }
}
