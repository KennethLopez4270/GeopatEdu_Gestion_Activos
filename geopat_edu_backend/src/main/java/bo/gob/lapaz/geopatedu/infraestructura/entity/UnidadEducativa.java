package bo.gob.lapaz.geopatedu.infraestructura.entity;

import bo.gob.lapaz.geopatedu.common.audit.AuditoriaBaseEntity;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "unidades_educativas")
public class UnidadEducativa extends AuditoriaBaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ue")
    private Integer idUe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_sie_infraestructura", nullable = false)
    private SieInfraestructura sieInfraestructura;

    @Column(name = "nombre_colegio", length = 150, nullable = false)
    private String nombreColegio;

    @Column(name = "codigo_sie_academico", length = 50, nullable = false)
    private String codigoSieAcademico;

    @Column(name = "turno", nullable = false)
    private Integer turno;

    @Column(name = "nivel_educativo", nullable = false)
    private Integer nivelEducativo;

    @Column(name = "cantidad_estudiantes", nullable = false)
    private Integer cantidadEstudiantes;

    @Column(name = "usuario_director_titular_actual")
    private Integer usuarioDirectorTitularActual;
}

