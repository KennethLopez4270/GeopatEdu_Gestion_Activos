package bo.gob.lapaz.geopatedu.inventario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteAsignacionesFuncionarioDTO {

    private Integer idUsuario;
    private String carnetIdentidad;
    private String apellidos;
    private String nombres;
    private String cargoSie;
    private String subalcaldia;
    private String nombreColegio;
    private String codigoSieAcademico;
    private String ubicacionCompleta;
    private String elaboradoPor;
    private LocalDateTime fechaEmision;
    private int totalActivos;

    @Builder.Default
    private List<BloqueAsignacionDTO> bloques = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BloqueAsignacionDTO {
        private String formularioRespaldo;
        private LocalDateTime fechaAsignacion;
        private String origenEtiqueta;

        @Builder.Default
        private List<ItemAsignacionDTO> items = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemAsignacionDTO {
        private String codigoPatrimonial;
        private String codigoAnterior;
        private String ambienteEstado;
        private String descripcion;
        private String actaRespaldo;
    }
}
