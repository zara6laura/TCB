package mx.gob.babien.tcb.service;

import mx.gob.babien.tcb.dto.login.LoginResponseDssDto;

public interface LoginService {
    LoginResponseDssDto consumirPerfilesUsuario(String usuario, String contrasenia);

    LoginResponseDssDto consumirPerfilesMenu(Integer perfil, String usuario, String contrasenia);

    LoginResponseDssDto cerrarSesion(String usuario, String contrasenia);
}
