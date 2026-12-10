package ar.com.costoclaro.categoria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CategoriaProductoDtos {

    private CategoriaProductoDtos() {
    }

    public record CategoriaDto(Long id, String nombre, String descripcion, boolean activa, long productos) {
        public static CategoriaDto de(CategoriaProducto c, long productos) {
            return new CategoriaDto(c.getId(), c.getNombre(), c.getDescripcion(), c.isActiva(), productos);
        }
    }

    public record GuardarCategoria(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 80, message = "Máximo 80 caracteres") String nombre,
            @Size(max = 200, message = "Máximo 200 caracteres") String descripcion,
            boolean activa) {
    }
}
