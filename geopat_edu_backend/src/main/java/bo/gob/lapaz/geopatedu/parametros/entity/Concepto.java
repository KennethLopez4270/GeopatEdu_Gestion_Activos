package bo.gob.lapaz.geopatedu.parametros.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "conceptos",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_conceptos_grupo_codigo", columnNames = { "grupo_id", "codigo" })
        }
)
public class Concepto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "concepto_id")
    private Integer conceptoId;

    @Column(name = "grupo_id", nullable = false)
    private Integer grupoId;

    @Column(name = "codigo", nullable = false)
    private Integer codigo;

    @Column(name = "descripcion", length = 120, nullable = false)
    private String descripcion;

    @Column(name = "marca_baja", nullable = false)
    private Boolean marcaBaja;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "usuario_creacion", nullable = false)
    private Integer usuarioCreacion;
}

