package bo.gob.lapaz.geopatedu.infraestructura.entity;

import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "historial_asignacion_directores")
public class HistorialAsignacionDirector {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_asignacion")
    private Integer idAsignacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue", nullable = false)
    private UnidadEducativa unidadEducativa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_director_saliente")
    private Usuario directorSaliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_director_entrante", nullable = false)
    private Usuario directorEntrante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario_ubm", nullable = false)
    private Usuario usuarioUbm;

    @Builder.Default
    @Column(name = "fecha_asignacion", nullable = false)
    private LocalDateTime fechaAsignacion = LocalDateTime.now();

    @Builder.Default
    @Column(name = "gestion", nullable = false)
    private Integer gestion = 2026;

    @Column(name = "tipo_asignacion", length = 50, nullable = false)
    private String tipoAsignacion; // "INTERFAZ_INDIVIDUAL", "MASIVA_ARCHIVO"

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_relevo_generado")
    private RelevoCustodia relevoGenerado;

    @Column(name = "observaciones", columnDefinition = "TEXT")
    private String observaciones;
}
