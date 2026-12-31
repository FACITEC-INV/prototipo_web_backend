package py.edu.facitec.pinv01_267.pinv01_267_ws.controllers;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ReadingAverageDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.services.ReadingService;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.DeviceOwnershipVerifier;

@RestController
@RequestMapping(path = "/api/readings")
public class ReadingController {

  @Autowired
  ReadingService readingService;

  @Autowired
  py.edu.facitec.pinv01_267.pinv01_267_ws.services.PartialReadingService partialReadingService;

  @Autowired
  DeviceOwnershipVerifier verifier;

  @PostMapping("/add")
  public ResponseEntity<Map<String, Object>> add(
      @RequestBody JsonNode body, Authentication authentication) {
    if (body == null || !body.isObject()) {
      throw new BadRequestException("INVALID_REQUEST");
    }
    verifier.verify(authentication, body.path("deviceId").asText());
    var result = partialReadingService.add(body);
    return ResponseEntity.ok(Map.of("success", true, "data", result));
  }

  /**
   * @param deviceId UUID of the device
   * @param year          Year of the readings (required)
   * @param month         Month of the readings (optional, required if day is
   *                      provided)
   * @param day           Day of the readings (optional)
   * @return List of average readings grouped by the specified granularity
   */
  @GetMapping("/averages")
  public ResponseDto<List<ReadingAverageDto>> getAverages(
      @RequestParam String location,
      @RequestParam Integer year,
      @RequestParam(required = false) Integer month,
      @RequestParam(required = false) Integer day) {
    List<ReadingAverageDto> result = readingService.getAverages(year, month, day, location);
    return ResponseDto.<List<ReadingAverageDto>>builder()
        .success(true)
        .response(result)
        .build();
  }

}
