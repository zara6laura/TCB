package mx.gob.babien.tcb.dto.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RegistroDto {
    @JsonIgnore
    private final Map<String, String> extraTextFields = new LinkedHashMap<>();

    @JsonProperty("idCte")
    @JsonAlias({"CLIENTE", "IDCTE", "ID_CTE", "ID_INTERNA", "ID.INTERNA"})
    private String idCte;
    @JsonProperty("nombre")
    @JsonAlias({"NOMBRE"})
    private String nombre;
    @JsonProperty("apePat")
    @JsonAlias({"APEPAT", "APAT", "PRIM-APE", "PRIM_APE"})
    private String apePat;
    @JsonProperty("apeMat")
    @JsonAlias({"APEMAT", "AMAT", "SEGU-APE", "SEGU_APE"})
    private String apeMat;
    @JsonProperty("fecNac")
    @JsonAlias({"FECNAC", "FEC-NACTO", "FEC_NACTO"})
    private String fecNac;
    @JsonProperty("curp")
    @JsonAlias({"CURP"})
    private String curp;
    @JsonProperty("estado")
    @JsonAlias({"ESTADO", "EDO"})
    private String estado;
    @JsonProperty("genero")
    @JsonAlias({"GENERO"})
    private String genero;
    @JsonProperty("tipoId")
    @JsonAlias({"TIPOID", "TPO-ID", "TPO_ID"})
    private String tipoId;
    @JsonProperty("idIdentificacion")
    @JsonAlias({"IDIDENTIFICACION", "NUM-ID", "NUM_ID", "IDEXTPE"})
    private String idIdentificacion;
    @JsonProperty("domicilio")
    @JsonAlias({"DOMICILIO", "DOMIC50"})
    private String domicilio;
    @JsonProperty("telefono")
    @JsonAlias({"TELEFONO", "TEL", "NUMTELDOM"})
    private String telefono;
    @JsonProperty("correo")
    @JsonAlias({"CORREO"})
    private String correo;
    @JsonProperty("codigoPostal")
    @JsonAlias({"CODIGOPOSTAL", "CP", "COD-POSTAL", "CODPOST", "CODPOSTAL"})
    private String codigoPostal;
    @JsonProperty("paisNacionalidad")
    @JsonAlias({"PAISNACIONALIDAD", "COD-PAIS-NAL", "PAISNACTO"})
    private String paisNacionalidad;
    @JsonProperty("rfc")
    @JsonAlias({"RFC"})
    private String rfc;
    @JsonProperty("municipio")
    @JsonAlias({"MUNICIPIO"})
    private String municipio;
    @JsonProperty("fechaAlta")
    @JsonAlias({"FECHAALTA", "FECALTA"})
    private String fechaAlta;
    @JsonProperty("riesgo")
    @JsonAlias({"RIESGO", "riesgo", "Riesgo"})
    private String riesgo;
    @JsonProperty("idCliente")
    @JsonAlias({"ID_CLIENTE", "ID.CLIENTE", "id.cliente", "IDCLIENTE", "idcliente"})
    private String idCliente;
    @JsonProperty("estatus")
    @JsonAlias({"ESTATUS", "Estatus"})
    private String estatus;
    @JsonProperty("descrip")
    @JsonAlias({"DESCRIP", "Descrip", "descripcion", "DESCRIPCION", "descError", "DESCERROR"})
    private String descrip;
    @JsonProperty("ACTIVO")
    private String activo;
    @JsonProperty("COD_TBL_REF")
    private String codTblRef;
    @JsonProperty("TotalPaginas")
    private String totalPaginas;
    @JsonProperty("CLAVE_FILA")
    private String claveFila;
    @JsonProperty("TotalRegistros")
    private String totalRegistros;
    @JsonProperty("ID")
    private String id;
    @JsonProperty("DESCR_LARGA")
    private String descrLarga;
    @JsonProperty("COD_APLCCN_SUBAPL")
    private String codAplccnSubapl;
    @JsonProperty("CONTENIDO_FILA")
    private String contenidoFila;
    @JsonProperty("DESCR_CORTA")
    private String descrCorta;
    @JsonProperty("PaginaActual")
    private String paginaActual;
    @JsonProperty("CODLOCALIDAD")
    private String codLocalidad;
    @JsonProperty("NOMLOCALIDAD")
    private String nomLocalidad;
    @JsonProperty("CODMNCPIO")
    private String codMncpio;
    @JsonProperty("NOMMNCPIO")
    private String nomMncpio;
    @JsonProperty("CODCIUDAD")
    private String codCiudad;
    @JsonProperty("NOMCIUDAD")
    private String nomCiudad;
    @JsonProperty("CODESTADO")
    private String codEstado;
    @JsonProperty("NOMESTADO")
    private String nomEstado;
    @JsonProperty("CODPAIS")
    private String codPais;
    @JsonProperty("NOMPAIS")
    private String nomPais;

    @JsonAnySetter
    public void captureExtraField(String key, Object value) {
        if (key == null || value == null) {
            return;
        }
        String text = String.valueOf(value);
        if (!text.isBlank()) {
            extraTextFields.put(key, text);
        }
    }

    public String findExtraTextValueByKey(String... keys) {
        if (keys == null || keys.length == 0 || extraTextFields.isEmpty()) {
            return null;
        }
        for (String key : keys) {
            String normalizedCandidate = normalizeKey(key);
            if (normalizedCandidate.isEmpty()) {
                continue;
            }
            for (Map.Entry<String, String> entry : extraTextFields.entrySet()) {
                if (normalizeKey(entry.getKey()).equals(normalizedCandidate)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    private static String normalizeKey(String key) {
        if (key == null) {
            return "";
        }
        return key.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
    }
}
