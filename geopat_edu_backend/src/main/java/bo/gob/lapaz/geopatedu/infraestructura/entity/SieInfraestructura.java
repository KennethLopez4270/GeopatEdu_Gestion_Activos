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
@Table(name = "sie_infraestructura")
public class SieInfraestructura extends AuditoriaBaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sie_infraestructura")
    private Integer idSieInfraestructura;

    @Column(name = "codigo_sie_infraestructura", length = 50, nullable = false)
    private String codigoSieInfraestructura;

    @Column(name = "nombre_edificio", length = 150, nullable = false)
    private String nombreEdificio;

    @Column(name = "area_poligono_gps", length = 255, nullable = false)
    private String areaPoligonoGps;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_distrito", nullable = false)
    private DistritoMunicipal distritoMunicipal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ue_responsable")
    private UnidadEducativa ueResponsable;
}

