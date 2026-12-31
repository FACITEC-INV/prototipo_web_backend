package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.UUID;
import jakarta.validation.Valid;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.QualityDiagnosticEvent;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.DeviceDiagnostic;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.DeviceDiagnostic.DiagnosticItem;

@Data
@NoArgsConstructor
@RequiredArgsConstructor
public class DeviceDiagnosticRequestDto {

  // Termina en uuid para que el mapper no intente mapear al id
  // del diagnóstico. Si no lanza error de tipo uuid a long
  @NonNull
  @JsonProperty("deviceId")
  @JsonAlias({"dispositivo_id", "dispositivoId"})
  private UUID deviceUuid;

  @JsonAlias("diagnostico")

  @Valid
  private DiagnosticDetailDto diagnostic;

  // --- CLASES INTERNAS ---

  @Data
  public static class DiagnosticDetailDto {
    private ItemDto temp;
    private ItemDto disk;
    private ItemDto power;
    private ItemDto arduino;
    @Valid
    private QualityDiagnosticEvent qualityEvent;
  }

  @Data
  public static class ItemDto {
    private String status;
    private String value;
    private String message;
  }

  // --- MÉTODOS DE MAPEO ---

  /** Mapeo al modelo. */
  public DeviceDiagnostic toEntity() {
    DeviceDiagnostic entity = new DeviceDiagnostic();

    if (this.diagnostic != null) {
      entity.setTemp(mapToDiagnosticItem(this.diagnostic.getTemp()));
      entity.setDisk(mapToDiagnosticItem(this.diagnostic.getDisk()));
      entity.setPower(mapToDiagnosticItem(this.diagnostic.getPower()));
      entity.setArduino(mapToDiagnosticItem(this.diagnostic.getArduino()));
      entity.setQualityEvent(this.diagnostic.getQualityEvent());
      if (this.diagnostic.getQualityEvent() != null) {
        entity.setQualityEventId(this.diagnostic.getQualityEvent().getEventId());
      }
    }

    return entity;
  }

  /** Mapeo al dto. */
  public static DeviceDiagnosticRequestDto fromEntity(DeviceDiagnostic entity) {
    if (entity == null)
      return null;

    UUID deviceId = (entity.getDevice() != null) ? entity.getDevice().getId() : null;
    DeviceDiagnosticRequestDto dto = new DeviceDiagnosticRequestDto(deviceId);

    DiagnosticDetailDto detail = new DiagnosticDetailDto();
    detail.setTemp(mapToItemDto(entity.getTemp()));
    detail.setDisk(mapToItemDto(entity.getDisk()));
    detail.setPower(mapToItemDto(entity.getPower()));
    detail.setArduino(mapToItemDto(entity.getArduino()));
    detail.setQualityEvent(entity.getQualityEvent());

    dto.setDiagnostic(detail);
    return dto;
  }

  // --- MÉTODOS DE MAPEO INTERNO ---

  private DiagnosticItem mapToDiagnosticItem(ItemDto dto) {
    if (dto == null)
      return null;
    DiagnosticItem entityItem = new DiagnosticItem();
    entityItem.setStatus(dto.getStatus());
    entityItem.setValue(dto.getValue());
    entityItem.setMessage(dto.getMessage());
    return entityItem;
  }

  private static ItemDto mapToItemDto(DiagnosticItem entity) {
    if (entity == null)
      return null;
    ItemDto dtoItem = new ItemDto();
    dtoItem.setStatus(entity.getStatus());
    dtoItem.setValue(entity.getValue());
    dtoItem.setMessage(entity.getMessage());
    return dtoItem;
  }

}
