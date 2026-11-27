package bo.gob.lapaz.geopatedu.inspeccion.service;

import bo.gob.lapaz.geopatedu.inspeccion.dto.DiscrepanciasUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.PadronAmbienteInspeccionDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.RegistrarInspeccionAmbienteRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ResultadoInspeccionAmbienteDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ResumenInspeccionUeDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.VerificacionPerimetralHistorialDTO;

import java.util.List;

public interface InspeccionPerimetralService {

    ValidarUbicacionResponseDTO validarUbicacion(ValidarUbicacionRequestDTO request, Integer idUsuarioOperador);

    EscaneoLibreResponseDTO escaneoLibre(EscaneoLibreRequestDTO request, Integer idUsuarioOperador);

    PadronAmbienteInspeccionDTO obtenerPadronAmbiente(Integer idAmbiente, Integer idUsuarioOperador);

    ResultadoInspeccionAmbienteDTO registrarInspeccionAmbiente(
            Integer idAmbiente, RegistrarInspeccionAmbienteRequestDTO request, Integer idUsuarioOperador);

    ResumenInspeccionUeDTO obtenerResumenUe(Integer idUe, Integer idUsuarioOperador);

    DiscrepanciasUbicacionResponseDTO listarDiscrepanciasUbicacion(
            Integer idUePropietaria,
            Integer idEdificioHallazgo,
            String tipoDiscrepancia,
            String busqueda,
            Integer idUsuarioOperador);

    byte[] generarConstanciaPdfAmbiente(Integer idAmbiente, Integer idUsuarioOperador);

    List<VerificacionPerimetralHistorialDTO> listarHistorialPorActivo(Integer idActivo, Integer idUsuarioOperador);
}
