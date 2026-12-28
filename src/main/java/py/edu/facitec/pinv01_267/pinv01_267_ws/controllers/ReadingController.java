package py.edu.facitec.pinv01_267.pinv01_267_ws.controllers;

import java.util.List;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingBatchRequest;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.services.ReadingService;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.DeviceOwnershipVerifier;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.ReadingBatchConstants;

@RestController
@RequestMapping(path = {"/api/readings", "/api/lecturas"})
public class ReadingController {

  @Autowired
  ReadingService readingService;

  @Autowired
  DeviceOwnershipVerifier verifier;

  @PostMapping("/add")
  public ResponseEntity<ResponseDto<String>> add(
      @Valid @RequestBody ReadingBatchRequest request, Authentication authentication) {
    if (request == null) {
      throw new BadRequestException(ReadingBatchConstants.INVALID_BATCH);
    }
    verifier.verify(authentication, request.getDeviceId());
    String status = readingService.addService(request);
    return ResponseEntity.ok(
        ResponseDto.<String>builder()
            .success(true)
            .response(status)
            .build());
  }

  /**
   * @param deviceId UUID of the device
   * @param year          Year of the readings (required)
   * @param month         Month of the readings (optional, required if day is
   *                      provided)
   * @param day           Day of the readings (optional)
   * @return List of average readings grouped by the specified granularity
   */
  @GetMapping({"/averages", "/promedios"})
  public ResponseDto<List<ReadingAverageDto>> getAverages(
      @RequestParam(required = false) String location,
      @RequestParam(required = false) String ubicacion,
      @RequestParam Integer year,
      @RequestParam(required = false) Integer month,
      @RequestParam(required = false) Integer day) {
    List<ReadingAverageDto> result = readingService.getAverages(year, month, day, location != null ? location : ubicacion);
    return ResponseDto.<List<ReadingAverageDto>>builder()
        .success(true)
        .response(result)
        .build();
  }

}
