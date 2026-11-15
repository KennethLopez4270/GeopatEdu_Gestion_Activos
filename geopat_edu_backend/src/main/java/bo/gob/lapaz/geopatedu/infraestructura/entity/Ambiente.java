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
@Table(name = "ambientes")
public class Ambiente extends AuditoriaBaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ambiente")
    private Integer idAmbiente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_sie_infraestructura", nullable = false)
    private SieInfraestructura sieInfraestructura;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue")
    private UnidadEducativa unidadEducativa;

    @Column(name = "nombre_ambiente", length = 100, nullable = false)
    private String nombreAmbiente;

    @Column(name = "tipo_uso", nullable = false)
    private Integer tipoUso;

    @Column(name = "categoria_espacio", nullable = false)
    private Integer categoriaEspacio;

    @Column(name = "nivel_escolar", nullable = false)
    private Integer nivelEscolar;

    @Column(name = "capacidad_alumnos", nullable = false)
    private Integer capacidadAlumnos;
}

