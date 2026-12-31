package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DeviceDiagnosticRequestDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.EntityNotFoundException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.DeviceDiagnostic;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceDiagnosticRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceRepository;

@Service
@Transactional
public class DeviceDiagnosticService {

  @Autowired
  private DeviceDiagnosticRepository diagnosticRepository;

  @Autowired
  private DeviceRepository deviceRepository;

  @Autowired
  private JavaMailSender mailSender;

  @Value("${notifications.recipients}")
  private String[] recipients;

  @Value("${spring.mail.username}")
  private String sender;

  /**
   * Guarda un diagnóstico asociado a un device.
   *
   * @param dto Objeto DTO que contiene los datos del diagnóstico a guardar,
   * @return {@Boolean} si el diagnóstico se guardó exitosamente o no,
   */
  public Boolean save(DeviceDiagnosticRequestDto dto) {
    try {
      UUID deviceId = dto.getDeviceUuid();
      if (deviceId == null)
        throw new EntityNotFoundException("Id del dispositivo inválido.");
      var qualityEvent = dto.getDiagnostic() == null ? null : dto.getDiagnostic().getQualityEvent();
      Device device = (qualityEvent == null ? deviceRepository.findById(deviceId)
          : deviceRepository.findByIdForUpdate(deviceId))
          .orElseThrow(
              () -> new EntityNotFoundException(
                  "No se encontró el dispositivo con el id = " + deviceId));
      if (qualityEvent != null) {
        var previous = diagnosticRepository.findByDevice_IdAndQualityEventId(deviceId, qualityEvent.getEventId());
        if (previous.isPresent()) {
          return Objects.equals(previous.get().getQualityEvent(), qualityEvent);
        }
      }
      DeviceDiagnostic diagnostic = dto.toEntity();
      diagnostic.setDevice(device);
      diagnosticRepository.save(diagnostic);
      evaluateDiagnostic(dto, device);
      return true;
    } catch (Exception e) {
      e.printStackTrace();
      return false;
    }
  }

  /**
   * Evalúa un diagnóstico en busca de condiciones críticas.
   *
   * @param dto            DTO que contiene los detalles del diagnóstico a evaluar
   * @param {@Device} device Device diagnosticado
   */
  private void evaluateDiagnostic(DeviceDiagnosticRequestDto dto, Device device) {
    var detail = dto.getDiagnostic();
    if (detail == null)
      return;

    Map<String, DeviceDiagnosticRequestDto.ItemDto> criticalItems = new HashMap<>();

    Map<String, DeviceDiagnosticRequestDto.ItemDto> diagnosticItems = new HashMap<>();
    diagnosticItems.put("Temperatura", detail.getTemp());
    diagnosticItems.put("Almacenamiento", detail.getDisk());
    diagnosticItems.put("Energía", detail.getPower());
    diagnosticItems.put("Arduino", detail.getArduino());

    diagnosticItems.forEach((component, values) -> {
      if (values != null && "CRITICAL".equalsIgnoreCase(values.getStatus())) {
        criticalItems.put(component, values);
      }
    });

    if (!criticalItems.isEmpty()) {
      notifyCritical(device, criticalItems);
    }
  }

  /**
   * Envía una notificación por email electrónico sobre fallas detectadas.
   *
   * @param {@Device} device Device que presenta fallas
   * @param fallas         Mapa que contiene los componentes con fallas
   */
  private void notifyCritical(Device device, Map<String, DeviceDiagnosticRequestDto.ItemDto> failures) {
    try {
      if (recipients == null || recipients.length == 0)
        throw new MailPreparationException("Lista de destinatarios inválida.");
      StringBuilder body = new StringBuilder();
      body.append("SISTEMA DE MONITOREO DE PINV01-267 - FACITEC\n");
      body.append("-------------------------------------------------\n\n");
      body.append("Se han detectado anomalías críticas en el siguiente nodo del sistema:\n");
      body.append("- ID Dispositivo: ").append(device.getId()).append("\n");
      body.append("- Río: ").append(device.getRiverName()).append("\n");
      body.append("- Ubicación: ").append(device.getLocation()).append("\n");
      body.append("- Última conexión: ").append(device.getLastConnectedAt()).append("\n\n");
      body.append("DETALLE DE LAS FALLAS:\n");
      body.append("-------------------------------------------------\n");
      failures.forEach((source, detail) -> {
        body.append("• Componente: ").append(source).append("\n");
        body.append("- Estado: ").append(detail.getStatus()).append("\n");
        body.append("- Valor: ").append(detail.getValue()).append("\n");
        body.append("- Mensaje: ").append(detail.getMessage()).append("\n");
        body.append("\n");
      });
      body.append("-------------------------------------------------\n");
      body.append("\nSe necesita verificar físicamente el equipo.");
      SimpleMailMessage message = new SimpleMailMessage();
      message.setFrom(sender);
      message.setTo(recipients != null ? recipients : new String[0]);
      message.setSubject("[PINV01-267] Falla de en Dispositivo");
      message.setText(body.toString());
      mailSender.send(message);
      System.out.println("[MAIL-INFO]: Alerta de correo enviada con éxito a los destinatarios.");
    } catch (Exception e) {
      e.printStackTrace();
      return;
    }
  }
}
