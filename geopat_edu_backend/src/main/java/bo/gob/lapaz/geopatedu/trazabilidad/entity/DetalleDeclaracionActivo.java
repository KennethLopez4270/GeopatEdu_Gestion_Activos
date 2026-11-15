package bo.gob.lapaz.geopatedu.trazabilidad.entity;

import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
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
@Table(name = "detalle_declaracion_activos")
public class DetalleDeclaracionActivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle_declaracion")
    private Integer idDetalleDeclaracion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_declaracion", nullable = false)
    private DeclaracionJurada declaracionJurada;

    @Column(name = "estado_fisico_al_firmar", nullable = false)
    private Integer estadoFisicoAlFirmar;

    @Column(name = "es_operativo_al_firmar", nullable = false)
    private Boolean esOperativoAlFirmar = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_activo", nullable = false)
    private ActivoFijo activoFijo;
}

