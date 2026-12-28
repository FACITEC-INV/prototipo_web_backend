package py.edu.facitec.pinv01_267.pinv01_267_ws.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.SubscriptionDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.services.SubscriptionService;

@RestController
@RequestMapping(path = {"/api/subscriptions", "/api/suscripciones"})
public class SubscriptionController {

  @Autowired
  private SubscriptionService subscriptionService;

  @PostMapping("/save")
  public ResponseEntity<ResponseDto<SubscriptionDto>> add(@RequestBody SubscriptionDto subscriptionDto) {
    SubscriptionDto result = subscriptionService.save(subscriptionDto);
    return ResponseEntity.ok(
        ResponseDto.<SubscriptionDto>builder()
            .success(true)
            .response(result)
            .build());
  }
}
