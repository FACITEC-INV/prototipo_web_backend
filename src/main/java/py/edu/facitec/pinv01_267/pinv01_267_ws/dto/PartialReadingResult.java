package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import java.util.List;
import java.util.UUID;

/** Only rejected source UUIDs; a successful empty list confirms all records. */
public record PartialReadingResult(UUID batchId, List<UUID> rejectedIds) {}
