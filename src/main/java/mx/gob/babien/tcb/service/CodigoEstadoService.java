package mx.gob.babien.tcb.service;

import mx.gob.babien.tcb.dto.request.CodigoEstadoRequestDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRegistroDto;

public interface CodigoEstadoService {
    CodigoEstadoRegistroDto consumirCodigoEstado(CodigoEstadoRequestDto request);
}
