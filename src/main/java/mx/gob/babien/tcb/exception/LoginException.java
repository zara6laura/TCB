package mx.gob.babien.tcb.exception;

public class LoginException extends RuntimeException {
    private final String codigo;
    private final String mensajeUsuario;

    public LoginException(String codigo, String mensajeUsuario) {
        super(mensajeUsuario);
        this.codigo = codigo;
        this.mensajeUsuario = mensajeUsuario;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getMensajeUsuario() {
        return mensajeUsuario;
    }
}
