package mx.gob.babien.tcb.service;

import mx.gob.babien.tcb.dto.request.CodigoEstadoRequestDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRegistroDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRespuestaDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRootDto;
import mx.gob.babien.tcb.exception.BadRequestException;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.repository.CodigoEstadoRepository;
import org.springframework.stereotype.Service;

@Service
public class CodigoEstadoServiceImpl implements CodigoEstadoService {
    private final CodigoEstadoRepository codigoEstadoRepository;

    public CodigoEstadoServiceImpl(CodigoEstadoRepository codigoEstadoRepository) {
        this.codigoEstadoRepository = codigoEstadoRepository;
    }

    @Override
    public CodigoEstadoRegistroDto consumirCodigoEstado(CodigoEstadoRequestDto request) {
        Integer codEstado = request == null ? null : request.getCodEstado();
        if (codEstado == null) {
            throw new BadRequestException("El campo CODESTADO es requerido.");
        }

        CodigoEstadoRootDto root = codigoEstadoRepository.consumirCodigoEstado(new CodigoEstadoRequestDto(codEstado));
        CodigoEstadoRespuestaDto respuesta = root == null ? null : root.getRespuesta();
        if (respuesta == null) {
            throw new ServiceIntegrationException("La respuesta del servicio de código de estado no tiene el nodo 'respuesta'.");
        }

        CodigoEstadoRegistroDto registro = respuesta.getResponseBansefi();
        if (registro == null) {
            String mensaje = normalize(respuesta.getMensaje());
            throw new ServiceIntegrationException(
                    mensaje == null
                            ? "La respuesta del servicio de código de estado no contiene datos en 'ResponseBansefi'."
                            : mensaje
            );
        }

        CodigoEstadoRegistroDto result = new CodigoEstadoRegistroDto();
        result.setCodLocalidad(normalize(registro.getCodLocalidad()));
        result.setNomLocalidad(normalize(registro.getNomLocalidad()));
        result.setCodCiudad(normalize(registro.getCodCiudad()));
        result.setNomCiudad(normalize(registro.getNomCiudad()));
        result.setCodEstado(normalize(registro.getCodEstado()));
        result.setNomEstado(normalize(registro.getNomEstado()));
        result.setCodPais(normalize(registro.getCodPais()));
        result.setNomPais(normalize(registro.getNomPais()));
        return result;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
