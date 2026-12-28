package py.edu.facitec.pinv01_267.pinv01_267_ws.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DeviceDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.services.DeviceService;

@RestController
@RequestMapping(path = {"/api/devices", "/api/dispositivos"})
public class DeviceController {

  @Autowired
  private DeviceService deviceService;

  @GetMapping("/all")
  public ResponseEntity<ResponseDto<List<DeviceDto>>> getAll() {
    List<DeviceDto> result = deviceService.findAll();
    return ResponseEntity.ok(
        ResponseDto.<List<DeviceDto>>builder()
            .success(true)
            .response(result)
            .build());
  }

}
