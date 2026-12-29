package mx.gob.babien.tcb.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AltaClienteRequestDto {
    @JsonProperty("ID-USUARIO")
    @NotBlank(message = "El campo ID-USUARIO es obligatorio.")
    private String idUsuario;
    @JsonProperty("TPO-ID")
    @NotBlank(message = "El campo TPO-ID es obligatorio.")
    private String tpoId;
    @JsonProperty("NUM-ID")
    @NotBlank(message = "El campo NUM-ID es obligatorio.")
    @Size(max = 30, message = "El número de identificación no debe exceder 30 caracteres.")
    private String numId;
    @JsonProperty("NUM-SUC")
    @NotBlank(message = "El campo NUM-SUC es obligatorio.")
    private String numSuc;
    @JsonProperty("GENERO")
    private String genero;
    @JsonProperty("NOMBRE")
    @NotBlank(message = "El campo NOMBRE es obligatorio.")
    @Size(max = 30, message = "El nombre no debe exceder 30 caracteres.")
    @Pattern(regexp = "^[A-Za-z ]*$", message = "El nombre solo puede contener letras y espacios, sin acentos ni caracteres especiales.")
    private String nombre;
    @JsonProperty("PRIM-APE")
    @NotBlank(message = "El campo PRIM-APE es obligatorio.")
    @Size(max = 30, message = "El apellido paterno no debe exceder 30 caracteres.")
    @Pattern(regexp = "^[A-Za-z ]*$", message = "El apellido paterno solo puede contener letras y espacios, sin acentos ni caracteres especiales.")
    private String primApe;
    @JsonProperty("SEGU-APE")
    @Size(max = 30, message = "El apellido materno no debe exceder 30 caracteres.")
    @Pattern(regexp = "^[A-Za-z ]*$", message = "El apellido materno solo puede contener letras y espacios, sin acentos ni caracteres especiales.")
    private String seguApe;
    @JsonProperty("REG-FISC")
    private String regFisc;
    @JsonProperty("RFC")
    private String rfc;
    @JsonProperty("CURP")
    @NotBlank(message = "El campo CURP es obligatorio.")
    private String curp;
    @JsonProperty("COD-PAIS-NAL")
    private String codPaisNal;
    @JsonProperty("COD-PAIS-RES")
    private String codPaisRes;
    @JsonProperty("COD-CNO")
    private String codCno;
    @JsonProperty("COD-CNAE")
    private String codCnae;
    @JsonProperty("FEC-NACTO")
    @NotBlank(message = "El campo FEC-NACTO es obligatorio.")
    private String fecNacto;
    @JsonProperty("COD-LOCALIDAD-NAC")
    private String codPostalLugNacto;
    @JsonProperty("COD-EDO-NAC")
    private String codEdoNac;
    @JsonProperty("COD-PAIS-NACTO")
    private String codPaisNacto;
    @JsonProperty("TRANS-NUM-DEPO")
    private String transNumDepo;
    @JsonProperty("TRANS-IMPT-DEPO")
    private String transImptDepo;
    @JsonProperty("TRANS-NUM-RETI")
    private String transNumReti;
    @JsonProperty("TRANS-IMPT-RETI")
    private String transImptReti;
    @JsonProperty("FTEINGR-HONORARIOS")
    private String fteingrHonorarios;
    @JsonProperty("FTEINGR-SUELDOS")
    private String fteingrSueldos;
    @JsonProperty("FTEINGR-ARRENDAMTO")
    private String fteingrArrendamto;
    @JsonProperty("FTEINGR-ACTV-COMERCI")
    private String fteingrActvComercial;
    @JsonProperty("FTEINGR-OTROS")
    private String fteingrOtros;
    @JsonProperty("FTEINGR-DESCRIBA-OTROS")
    private String fteingrDescribaOtros;
    @JsonProperty("FTEINGR-MTO-MEN-INGR")
    private String fteingrMtoMenIngresos;
    @JsonProperty("USOCTA-PAGO-SERVS")
    private String usoctaPagoServs;
    @JsonProperty("USOCTA-OTROS")
    private String usoctaOtros;
    @JsonProperty("USOCTA-DESCRIBA-OTRO")
    private String usoctaDescribaOtros;
    @JsonProperty("OPEREA-PORC-PROPIOS")
    private String opereaPorcPropios;
    @JsonProperty("OPEREA-PORC-TERCEROS")
    private String opereaPorcTerceros;
    @JsonProperty("PEP-S-N")
    private String personaPoliExpuesta;
    @JsonProperty("PEP-CUAL")
    private String personaPoliExpuestaDesc;
    @JsonProperty("REL-PEP-S-N")
    private String relPersonaPoliExpuest;
    @JsonProperty("REL-PEP-CUAL")
    private String relPersonaPoliExpuestDesc;
    @JsonProperty("PEP-NOMBRE")
    private String relPersonaPoliExpuestNom;
    @JsonProperty("DOM-NUM-TELEF-DOM")
    private String domNumTelefDom;
    @JsonProperty("DOM-TIPO-CALLE")
    private String domTipoCalle;
    @JsonProperty("DOM-NOMB-CALLE")
    private String domNombCalle;
    @JsonProperty("DOM-NUM-EXT")
    private String domNumExt;
    @JsonProperty("DOM-NUM-INT")
    private String domNumInt;
    @JsonProperty("DOM-NOMB-COLONIA")
    private String domNombColonia;
    @JsonProperty("DOM-COD-POSTAL")
    private String domCodPostal;
    @JsonProperty("DOM-COD-PAIS")
    private String domNombPais;
    @JsonProperty("NOMB-CORREO")
    private String nombCorreo;
    @JsonProperty("COD-DOC1")
    private String codDoc1;
    @JsonProperty("DESC-COD1")
    private String descCod1;
    @JsonProperty("COD-DOC2")
    private String codDoc2;
    @JsonProperty("DESC-COD2")
    private String descCod2;
    @JsonProperty("COD-DOC3")
    private String codDoc3;
    @JsonProperty("DESC-COD3")
    private String descCod3;
    @JsonProperty("COD-DOC4")
    private String codDoc4;
    @JsonProperty("DESC-COD4")
    private String descCod4;
    @JsonProperty("OPEREA-DEPOSITOS")
    private String operaDepositos;
    @JsonProperty("OPEREA-RETIROS")
    private String operaRetiros;
    @JsonProperty("OPEREA-COBRO-GIROS")
    private String operaCobroGiros;
    @JsonProperty("OPEREA-TRANSFERENCIA")
    private String operaTransferencias;
    @JsonProperty("USOCTA-ADM-INGRE-Y-G")
    private String usoctaAdmIngreYGasts;
    @JsonProperty("USOCTA-DEPTO-NOMIN")
    private String usoctaDeptoNomin;
    @JsonProperty("DOM-REG-OCUPACION")
    private String domRegOcupacion;
    @JsonProperty("COD-ESTADO-CIVIL")
    private String codEdoCivil;
    @JsonProperty("COD-REG-MATRIMONIO")
    private String codRegMatrimonio;

}
