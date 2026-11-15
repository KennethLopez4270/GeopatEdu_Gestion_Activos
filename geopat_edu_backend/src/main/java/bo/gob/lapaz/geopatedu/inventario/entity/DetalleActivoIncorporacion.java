package bo.gob.lapaz.geopatedu.inventario.entity;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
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

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "detalle_activos_incorporacion")
public class DetalleActivoIncorporacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle_inc")
    private Integer idDetalleInc;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_solicitud_inc", nullable = false)
    private SolicitudIncorporacion solicitudIncorporacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ambiente", nullable = false)
    private Ambiente ambiente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_catalogo")
    private CatalogoBien catalogoBien;

    @Column(name = "nombre_bien", length = 150, nullable = false)
    private String nombreBien;

    @Column(name = "estado_fisico", nullable = false)
    private Integer estadoFisico;

    @Column(name = "descripcion_caracteristicas", columnDefinition = "TEXT", nullable = false)
    private String descripcionCaracteristicas;

    @Column(name = "costo_adquisicion", precision = 10, scale = 2, nullable = false)
    private BigDecimal costoAdquisicion;

    @Column(name = "foto_evidencia", columnDefinition = "bytea", nullable = false)
    private byte[] fotoEvidencia;

    @Column(name = "evidencia_foto", columnDefinition = "TEXT")
    private String evidenciaFoto;
}

