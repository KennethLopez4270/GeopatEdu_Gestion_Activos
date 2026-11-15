package bo.gob.lapaz.geopatedu.infraestructura.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(name = "subalcaldias")
public class Subalcaldia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_subalcaldia")
    private Integer idSubalcaldia;

    @Column(name = "nombre_subalcaldia", length = 100, nullable = false)
    private String nombreSubalcaldia;
}

