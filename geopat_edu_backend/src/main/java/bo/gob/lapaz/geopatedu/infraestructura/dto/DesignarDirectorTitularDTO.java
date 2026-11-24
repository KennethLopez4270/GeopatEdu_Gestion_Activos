package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Solicitud exclusiva de UBM (Rol 1) para designar o actualizar manualmente el Director Titular de una Unidad Educativa")
public class DesignarDirectorTitularDTO {

    @Schema(description = "ID del usuario con Rol 4 (Director de Unidad Educativa) a designar como titular", example = "7")
    private Integer idDirectorTitular;

    @Schema(description = "ID del Administrador UBM (Rol 1) que ejecuta la designación", example = "1")
    private Integer usuarioUbm;

    @Schema(description = "Observación o motivo de la designación manual", example = "Designación manual de director titular por memorándum UBM")
    private String observaciones;
}
