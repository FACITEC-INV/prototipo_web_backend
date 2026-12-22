package py.edu.facitec.pinv01_267.pinv01_267_ws.sevices;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.LecturaDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.LecturasReveicedDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.PromedioLecturaDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.BadRequestException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Dispositivo;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Lectura;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.LecturaRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.ReadingBatchConstants;

@Service
public class LecturaService extends BaseService<Lectura, LecturaDto> {

  @PersistenceContext
  EntityManager entity;
  @Autowired
  private DispositivoAdminService dispSer;
  @Autowired
  private LecturaRepository lecturaRepository;

  public LecturaService() {
    super(Lectura.class, LecturaDto.class);
  }

  // TODO: enviar la fecha de la última lectura para sincronización

  @Transactional
  public String addService(LecturasReveicedDto lecReq) {
    if (lecReq == null || lecReq.getLoteId() == null || lecReq.getLoteId().isBlank()
        || lecReq.getLecturas() == null || lecReq.getLecturas().isEmpty()) {
      throw new BadRequestException(ReadingBatchConstants.LOTE_INVALIDO);
    }

    UUID loteId;
    UUID dispositivoId;
    try {
      loteId = UUID.fromString(lecReq.getLoteId());
      dispositivoId = UUID.fromString(lecReq.getDispositivoId());
    } catch (IllegalArgumentException | NullPointerException e) {
      throw new BadRequestException(ReadingBatchConstants.LOTE_INVALIDO);
    }

    Dispositivo disp = dispSer.getByIdForUpdate(dispositivoId);
    long existentes = lecturaRepository.countByDispositivoIdAndLoteId(dispositivoId, loteId);
    String estado = ReadingBatchConstants.LOTE_GUARDADO;

    if (existentes > 0) {
      if (existentes == lecReq.getLecturas().size()) {
        dispSer.lastConectionUpdate(disp);
        return estado;
      }
      lecturaRepository.deleteByDispositivoIdAndLoteId(dispositivoId, loteId);
      estado = ReadingBatchConstants.LOTE_ACTUALIZADO;
    }

    int BATCH_SIZE = 50;
    int iteration = 0;
    for (LecturaDto lecDto : lecReq.getLecturas()) {
      Lectura lec = convertToEntity(lecDto);
      lec.setDispositivo(disp);
      lec.setLoteId(loteId);
      entity.persist(lec);
      iteration++;
      if (iteration % BATCH_SIZE == 0) {
        entity.flush();
        entity.clear();
      }
    }

    entity.flush();
    entity.clear();
    dispSer.lastConectionUpdate(disp);
    return estado;
  }

  public List<PromedioLecturaDto> getAverages(Integer year, Integer month, Integer day, String ubicacion) {
    Dispositivo dispositivo = dispSer.getByUbicacion(ubicacion);
    if (year != null && month != null && day != null) {
      return lecturaRepository.findAverageByHour(year, month, day, dispositivo.getId());
    } else if (year != null && month != null) {
      return lecturaRepository.findAverageByDay(year, month, dispositivo.getId());
    } else if (year != null) {
      return lecturaRepository.findAverageByMonth(year, dispositivo.getId());
    } else {
      throw new IllegalArgumentException("Debe enviar por lo menos el año, mes y día son opcionales");
    }
  }

}
