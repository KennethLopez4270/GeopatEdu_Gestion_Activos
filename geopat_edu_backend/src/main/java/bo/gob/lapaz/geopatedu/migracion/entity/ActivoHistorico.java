package bo.gob.lapaz.geopatedu.migracion.entity;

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

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "activo_historico")
public class ActivoHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_activo_historico")
    private Integer idActivoHistorico;

    @Column(name = "fecha_vinculacion", nullable = false)
    private LocalDateTime fechaVinculacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_activo", nullable = false)
    private ActivoFijo activoFijo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_historico_activo", nullable = false)
    private RegistroHistoricoActivo registroHistoricoActivo;
}

