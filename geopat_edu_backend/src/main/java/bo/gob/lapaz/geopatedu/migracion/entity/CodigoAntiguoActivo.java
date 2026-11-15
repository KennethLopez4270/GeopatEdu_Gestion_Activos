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
@Table(name = "codigos_antiguos_activo")
public class CodigoAntiguoActivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_codigo_antiguo")
    private Integer idCodigoAntiguo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_historico_activo", nullable = false)
    private RegistroHistoricoActivo registroHistoricoActivo;

    @Column(name = "tipo_codigo", nullable = false)
    private Integer tipoCodigo;

    @Column(name = "valor_codigo", length = 50, nullable = false)
    private String valorCodigo;
}

