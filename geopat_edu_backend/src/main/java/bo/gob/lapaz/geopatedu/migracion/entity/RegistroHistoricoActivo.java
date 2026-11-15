package bo.gob.lapaz.geopatedu.migracion.entity;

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
@Table(name = "registro_historico_activo")
public class RegistroHistoricoActivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historico_activo")
    private Integer idHistoricoActivo;

    @Column(name = "descripcion_original", length = 255, nullable = false)
    private String descripcionOriginal;

    @Column(name = "estado_original", length = 50, nullable = false)
    private String estadoOriginal;

    @Column(name = "dotacion_original", length = 100, nullable = false)
    private String dotacionOriginal;

    @Column(name = "ubicacion_original", length = 150, nullable = false)
    private String ubicacionOriginal;

    @Column(name = "observaciones_excel", columnDefinition = "TEXT")
    private String observacionesExcel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_historico_custodio", nullable = false)
    private RegistroHistoricoCustodio registroHistoricoCustodio;
}

