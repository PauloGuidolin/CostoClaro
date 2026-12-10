package ar.com.costoclaro.auth;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.auth.AuthDtos.Login;
import ar.com.costoclaro.auth.AuthDtos.Registro;
import ar.com.costoclaro.auth.AuthDtos.RespuestaSesion;
import ar.com.costoclaro.admin.RubroRepositorio;
import ar.com.costoclaro.seguridad.SesionActual;
import ar.com.costoclaro.usuario.UsuarioDtos.UsuarioDto;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class AuthControlador {

    private final AuthServicio servicio;

    private final RubroRepositorio rubros;

    public AuthControlador(AuthServicio servicio, RubroRepositorio rubros) {
        this.servicio = servicio;
        this.rubros = rubros;
    }

    @PostMapping("/auth/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaSesion registro(@Valid @RequestBody Registro datos) {
        return servicio.registrar(datos);
    }

    @PostMapping("/auth/login")
    public RespuestaSesion login(@Valid @RequestBody Login datos) {
        return servicio.ingresar(datos);
    }

    @GetMapping("/auth/yo")
    public UsuarioDto yo() {
        return servicio.yo(SesionActual.usuario().id());
    }

    @GetMapping("/rubros")
    public List<String> rubros() {
        return rubros.nombresActivos();
    }

    @GetMapping("/salud")
    public Map<String, String> salud() {
        return Map.of("estado", "ok", "sistema", "CostoClaro API");
    }
}
