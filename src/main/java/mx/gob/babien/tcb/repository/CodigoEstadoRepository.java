package mx.gob.babien.tcb.repository;

import mx.gob.babien.tcb.dto.request.CodigoEstadoRequestDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRootDto;

public interface CodigoEstadoRepository {
    CodigoEstadoRootDto consumirCodigoEstado(CodigoEstadoRequestDto request);
}
