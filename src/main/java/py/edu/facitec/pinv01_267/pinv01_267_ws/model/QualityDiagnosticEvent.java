package py.edu.facitec.pinv01_267.pinv01_267_ws.model;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** One immutable QC transition. Stored inside the existing diagnostic row. */
@Data
public class QualityDiagnosticEvent {
  @NotNull private UUID eventId;
  @NotNull private UUID readingId;
  @NotNull @JsonFormat(shape = JsonFormat.Shape.STRING) private OffsetDateTime observedAt;
  @NotNull @JsonFormat(shape = JsonFormat.Shape.STRING) private OffsetDateTime evaluatedAt;
  @NotNull @Pattern(regexp = "ph|ec|do|temp|turb") private String parameter;
  @NotNull @Pattern(regexp = "gross_range|spike|flat_line") private String test;
  @NotNull @Pattern(regexp = "anomaly|severity_change|recovery") private String transition;
  private Double value;
  @NotNull @Size(min = 1, max = 16) private String unit;
  @NotNull private ObjectNode threshold;
  @NotNull private Integer flag;

  @JsonIgnore
  @AssertTrue(message = "Inconsistent QC transition, flag, or non-finite value")
  public boolean isConsistent() {
    if (flag == null || transition == null || threshold == null) return false;
    if (value != null && !Double.isFinite(value)) return false;
    if (threshold.size() > 16 || threshold.toString().length() > 2048) return false;
    return "recovery".equals(transition) ? flag == 1 && value != null
        : Set.of("anomaly", "severity_change").contains(transition) && (flag == 3 || flag == 4);
  }
}
