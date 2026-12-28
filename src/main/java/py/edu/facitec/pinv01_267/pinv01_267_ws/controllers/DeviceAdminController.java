package py.edu.facitec.pinv01_267.pinv01_267_ws.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.DeviceAdminDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.services.DeviceAdminService;

@RestController
@RequestMapping(path = {"/api/admin/devices", "/api/admin/dispositivos"})
public class DeviceAdminController {

    @Autowired
    private DeviceAdminService deviceService;

    @GetMapping("/all")
    public ResponseEntity<ResponseDto<List<DeviceAdminDto>>> getAll() {
        List<DeviceAdminDto> result = deviceService.findAll();
        return ResponseEntity.ok(
                ResponseDto.<List<DeviceAdminDto>>builder()
                        .success(true)
                        .response(result)
                        .build());
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<ResponseDto<DeviceAdminDto>> get(@PathVariable String id) {
        DeviceAdminDto result = deviceService.getById(id);
        return ResponseEntity.ok(
                ResponseDto.<DeviceAdminDto>builder()
                        .success(true)
                        .response(result)
                        .build());
    }

    @PostMapping("/save")
    public ResponseEntity<ResponseDto<DeviceAdminDto>> add(@RequestBody DeviceAdminDto dispositivoDto) {
        DeviceAdminDto result = deviceService.save(dispositivoDto);
        return ResponseEntity.ok(
                ResponseDto.<DeviceAdminDto>builder()
                        .success(true)
                        .response(result)
                        .build());
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<ResponseDto<String>> delete(@PathVariable String id) {
        boolean result = deviceService.delete(id);
        return ResponseEntity.ok(
            ResponseDto.<String>builder()
                    .success(result)
                    .response("Eliminado correctamente")
                    .build());
    }

    @GetMapping("/search/{term}")
    public ResponseEntity<ResponseDto<List<DeviceAdminDto>>> search(@PathVariable String term) {
        List<DeviceAdminDto> result = deviceService.search(term);
        return ResponseEntity.ok(
                ResponseDto.<List<DeviceAdminDto>>builder()
                        .success(true)
                        .response(result)
                        .build());
    }
}
