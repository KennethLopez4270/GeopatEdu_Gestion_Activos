package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionDTO;

import java.util.List;

public interface IncorporacionService {

    SolicitudIncorporacionDTO crearSolicitudIncorporacion(SolicitudIncorporacionCreateDTO dto);

    SolicitudIncorporacionDTO evaluarSolicitudUbm(Integer idSolicitudInc, EvaluacionIncorporacionDTO dto);

    List<SolicitudIncorporacionDTO> listarPorEstado(Integer estadoTramite);

    List<SolicitudIncorporacionDTO> listarPorUnidadEducativa(Integer idUe);

    List<SolicitudIncorporacionDTO> listarTodas();

    List<SolicitudIncorporacionDTO> listarPorUsuarioDirector(Integer idUsuario);

    byte[] obtenerDocumentoRespaldo(Integer idSolicitudInc);

    byte[] generarPdfActaOficial(Integer idSolicitudInc);
}

