package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.DistritoMunicipalDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SubalcaldiaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;

import java.util.List;

public interface SieInfraestructuraService {

    List<SubalcaldiaDTO> listarSubalcaldias();

    List<DistritoMunicipalDTO> listarDistritosPorSubalcaldia(Integer idSubalcaldia);

    SieInfraestructuraDTO registrarInfraestructura(SieInfraestructuraCreateDTO dto);

    List<SieInfraestructuraDTO> listarInfraestructurasActivas();

    ValidacionGpsResponseDTO validarPerimetroGps(ValidacionGpsRequestDTO dto);

    SieInfraestructuraDTO designarUeResponsable(Integer idSieInfraestructura, bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto);

    SieInfraestructuraDTO actualizarInfraestructura(Integer idSieInfraestructura, bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO dto);
}

