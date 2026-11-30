package mx.gob.babien.tcb.service;

import mx.gob.babien.tcb.dto.login.LoginResponseDssDto;
import mx.gob.babien.tcb.exception.LoginException;
import mx.gob.babien.tcb.repository.LoginRepository;
import org.springframework.stereotype.Service;

@Service
public class LoginServiceImpl implements LoginService {
    private final LoginRepository loginRepository;

    public LoginServiceImpl(LoginRepository loginRepository) {
        this.loginRepository = loginRepository;
    }

    @Override
    public LoginResponseDssDto consumirPerfilesUsuario(String usuario, String contrasenia) {
        validateCredenciales(usuario, contrasenia);
        return loginRepository.consumirPerfilesUsuario(usuario.trim(), contrasenia);
    }

    @Override
    public LoginResponseDssDto consumirPerfilesMenu(Integer perfil, String usuario, String contrasenia) {
        if (perfil == null || perfil <= 0) {
            throw new LoginException("PERFIL_INVALIDO", "Debes seleccionar un perfil válido.");
        }
        validateCredenciales(usuario, contrasenia);
        return loginRepository.consumirPerfilesMenu(perfil, usuario.trim(), contrasenia);
    }

    @Override
    public LoginResponseDssDto cerrarSesion(String usuario, String contrasenia) {
        validateCredenciales(usuario, contrasenia);
        return loginRepository.cerrarSesion(usuario.trim(), contrasenia);
    }

    private void validateCredenciales(String usuario, String contrasenia) {
        if (usuario == null || usuario.isBlank()) {
            throw new LoginException("USUARIO_INVALIDO", "El usuario es obligatorio.");
        }
        if (contrasenia == null || contrasenia.isBlank()) {
            throw new LoginException("CONTRASENA_INVALIDA", "La contraseña es obligatoria.");
        }
    }
}
