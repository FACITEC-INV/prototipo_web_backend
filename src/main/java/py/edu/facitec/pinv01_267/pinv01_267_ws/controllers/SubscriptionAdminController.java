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

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.SubscriptionDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.services.SubscriptionAdminService;

@RestController
@RequestMapping(path = {"/api/admin/subscriptions", "/api/admin/suscripciones"})
public class SubscriptionAdminController {

  @Autowired
  private SubscriptionAdminService subscriptionService;

  @GetMapping("/all")
  public ResponseEntity<ResponseDto<List<SubscriptionDto>>> getAll() {
    List<SubscriptionDto> result = subscriptionService.findAll();
    return ResponseEntity.ok(
        ResponseDto.<List<SubscriptionDto>>builder()
            .success(true)
            .response(result)
            .build());
  }

  @GetMapping("/get/{id}")
  public ResponseEntity<ResponseDto<SubscriptionDto>> get(@PathVariable Long id) {
    SubscriptionDto result = subscriptionService.getById(id);
    return ResponseEntity.ok(
        ResponseDto.<SubscriptionDto>builder()
            .success(true)
            .response(result)
            .build());
  }

  @PostMapping("/save")
  public ResponseEntity<ResponseDto<SubscriptionDto>> add(@RequestBody SubscriptionDto subscriptionDto) {
    SubscriptionDto result = subscriptionService.save(subscriptionDto);
    return ResponseEntity.ok(
        ResponseDto.<SubscriptionDto>builder()
            .success(true)
            .response(result)
            .build());
  }

  @DeleteMapping("/delete/{id}")
  public ResponseEntity<ResponseDto<String>> delete(@PathVariable Long id) {
    boolean result = subscriptionService.delete(id);
    return ResponseEntity.ok(
        ResponseDto.<String>builder()
            .success(result)
            .response("Eliminado correctamente")
            .build());
  }

  @GetMapping("/search/{term}")
  public ResponseEntity<ResponseDto<List<SubscriptionDto>>> search(@PathVariable String term) {
    List<SubscriptionDto> result = subscriptionService.search(term);
    return ResponseEntity.ok(
        ResponseDto.<List<SubscriptionDto>>builder()
            .success(true)
            .response(result)
            .build());
  }
}
