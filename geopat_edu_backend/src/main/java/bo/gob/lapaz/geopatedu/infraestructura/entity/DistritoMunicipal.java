package bo.gob.lapaz.geopatedu.infraestructura.entity;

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
@Table(name = "distritos_municipales")
public class DistritoMunicipal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_distrito")
    private Integer idDistrito;

    @Column(name = "numero_distrito", nullable = false)
    private Integer numeroDistrito;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_subalcaldia", nullable = false)
    private Subalcaldia subalcaldia;
}

