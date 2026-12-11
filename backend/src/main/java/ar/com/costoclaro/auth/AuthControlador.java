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

import ar.com.costoclaro.auth.AuthDtos.Enlace;
import ar.com.costoclaro.auth.AuthDtos.Login;
import ar.com.costoclaro.auth.AuthDtos.NuevaPassword;
import ar.com.costoclaro.auth.AuthDtos.PedidoRecuperacion;
import ar.com.costoclaro.usuario.EnlacesServicio;
import ar.com.costoclaro.usuario.EnlacesServicio.DatosEnlace;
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
    private final EnlacesServicio enlaces;

    public AuthControlador(AuthServicio servicio, RubroRepositorio rubros, EnlacesServicio enlaces) {
        this.enlaces = enlaces;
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

    /** Historia #3, criterio 6: siempre responde lo mismo, exista o no el email. */
    @PostMapping("/auth/recuperar")
    public Map<String, String> recuperar(@Valid @RequestBody PedidoRecuperacion datos) {
        enlaces.solicitarRecuperacion(datos.email());
        return Map.of("mensaje", "Si el email está registrado, vas a recibir un enlace válido por "
                + EnlacesServicio.MINUTOS_RECUPERACION + " minutos para crear una contraseña nueva.");
    }

    /** Verifica un enlace de recuperación o de invitación antes de mostrar el formulario. */
    @PostMapping("/auth/enlace")
    public DatosEnlace enlace(@Valid @RequestBody Enlace datos) {
        return enlaces.consultar(datos.token());
    }

    /** Historia #3, criterio 7. */
    @PostMapping("/auth/restablecer")
    public Map<String, String> restablecer(@Valid @RequestBody NuevaPassword datos) {
        enlaces.restablecer(datos.token(), datos.password());
        return Map.of("mensaje", "Listo, tu contraseña quedó guardada. Ya podés ingresar.");
    }

    /** Historia #4, criterio 5: cierra la sesión e invalida el token. */
    @PostMapping("/auth/salir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salir(@org.springframework.web.bind.annotation.RequestHeader("Authorization") String autorizacion) {
        servicio.salir(autorizacion.substring(7));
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
