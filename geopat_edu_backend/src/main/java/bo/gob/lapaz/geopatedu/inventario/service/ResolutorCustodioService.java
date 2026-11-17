package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;

public interface ResolutorCustodioService {

    /**
     * Resuelve el ID del usuario custodio que debe asumir la responsabilidad patrimonial de un bien
     * en función de la exclusividad del ambiente físico y la institución responsable de lo compartido (Regla 3).
     *
     * @param ambiente Ambiente donde está o se trasladará el activo
     * @param custodioFallback Custodio actual o solicitante como respaldo
     * @return ID del usuario director custodio
     */
    Integer resolverCustodioPorAmbiente(Ambiente ambiente, Integer custodioFallback);
}
