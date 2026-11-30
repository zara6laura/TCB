package mx.gob.babien.tcb.repository;

import mx.gob.babien.tcb.dto.login.LoginResponseDssDto;

public interface LoginRepository {
    LoginResponseDssDto consumirPerfilesUsuario(String usuario, String contrasenia);

    LoginResponseDssDto consumirPerfilesMenu(Integer perfil, String usuario, String contrasenia);

    LoginResponseDssDto cerrarSesion(String usuario, String contrasenia);
}
