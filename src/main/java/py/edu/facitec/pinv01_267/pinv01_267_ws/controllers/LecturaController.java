package py.edu.facitec.pinv01_267.pinv01_267_ws.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.LecturasReveicedDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.PromedioLecturaDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.ResponseDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.sevices.LecturaService;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.DeviceOwnershipVerifier;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.ReadingBatchConstants;

@RestController
@RequestMapping(path = "/api/lecturas")
public class LecturaController {

  @Autowired
  LecturaService lecServ;

  @Autowired
  DeviceOwnershipVerifier verificador;

  @PostMapping("/add")
  public ResponseEntity<ResponseDto<String>> add(
      @RequestBody LecturasReveicedDto lecReq, Authentication authentication) {
    if (lecReq == null) {
      throw new BadRequestException(ReadingBatchConstants.LOTE_INVALIDO);
    }
    verificador.verify(authentication, lecReq.getDispositivoId());
    String estado = lecServ.addService(lecReq);
    return ResponseEntity.ok(
        ResponseDto.<String>builder()
            .success(true)
            .response(estado)
            .build());
  }

  /**
   * @param dispositivoId UUID of the device
   * @param year          Year of the readings (required)
   * @param month         Month of the readings (optional, required if day is
   *                      provided)
   * @param day           Day of the readings (optional)
   * @return List of average readings grouped by the specified granularity
   */
  @GetMapping("/promedios")
  public ResponseDto<List<PromedioLecturaDto>> getAverages(
      @RequestParam String ubicacion,
      @RequestParam Integer year,
      @RequestParam(required = false) Integer month,
      @RequestParam(required = false) Integer day) {
    List<PromedioLecturaDto> result = lecServ.getAverages(year, month, day, ubicacion);
    return ResponseDto.<List<PromedioLecturaDto>>builder()
        .success(true)
        .response(result)
        .build();
  }

}
