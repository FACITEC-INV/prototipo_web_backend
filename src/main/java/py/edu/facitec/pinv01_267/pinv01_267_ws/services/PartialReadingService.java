package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.sql.SQLException;
import java.util.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.PartialReadingResult;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;

@Service
@RequiredArgsConstructor
public class PartialReadingService {
  private final PartialReadingWriter writer;
  private final ObjectMapper mapper;
  private final Validator validator;

  public PartialReadingResult add(JsonNode request) {
    UUID deviceId = uuid(request.path("deviceId"));
    UUID batchId = uuid(request.path("batchId"));
    JsonNode rows = request.path("readings");
    if (!rows.isArray() || rows.isEmpty() || rows.size() > 1000) {
      throw new BadRequestException("INVALID_BATCH");
    }
    // Unidentifiable or duplicate members cannot be acknowledged safely by UUID.
    Set<UUID> ids = new HashSet<>();
    for (JsonNode row : rows) {
      if (!row.isObject() || !ids.add(uuid(row.path("id")))) {
        throw new BadRequestException("INVALID_BATCH");
      }
    }
    List<UUID> rejected = new ArrayList<>();
    for (JsonNode row : rows) {
      UUID id = uuid(row.path("id"));
      ReadingDto dto = null;
      String reason = null;
      try {
        ObjectNode content = ((ObjectNode) row).deepCopy();
        content.remove("id");
        dto = mapper.treeToValue(content, ReadingDto.class);
        if (!validator.validate(dto).isEmpty() || !finite(dto)) reason = "INVALID_READING";
      } catch (JsonProcessingException | IllegalArgumentException ex) {
        reason = "INVALID_READING";
      }
      boolean accepted;
      try {
        accepted = writer.write(deviceId, batchId, id, row, dto, reason);
      } catch (RuntimeException ex) {
        // Only definite row-data SQL errors may be recorded as rejection.
        // Availability, locking, schema and unknown errors remain retryable HTTP errors.
        if (!dataFailure(ex)) throw ex;
        accepted = writer.write(deviceId, batchId, id, row, null, "DATABASE_DATA_CONSTRAINT");
      }
      if (!accepted) rejected.add(id);
    }
    return new PartialReadingResult(batchId, rejected);
  }

  private static UUID uuid(JsonNode node) {
    try { return UUID.fromString(node.asText()); }
    catch (IllegalArgumentException ex) { throw new BadRequestException("INVALID_BATCH"); }
  }

  private static boolean finite(ReadingDto dto) {
    return Arrays.asList(dto.getPh(), dto.getDO(), dto.getEc(), dto.getTds(), dto.getTurb(), dto.getTemp())
        .stream().allMatch(v -> v == null || Double.isFinite(v));
  }

  private static boolean dataFailure(Throwable error) {
    for (Throwable cause = error; cause != null; cause = cause.getCause()) {
      if (cause instanceof SQLException sql) {
        String state = sql.getSQLState();
        return state != null && (state.startsWith("22") || state.equals("23514") || state.equals("23502"));
      }
    }
    return false;
  }
}
