package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.inventario.dto.DotacionActaFirmadaArchivoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionAprobarRegistrarDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionValidarActaDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionDTO;

import java.util.List;

public interface SolicitudDotacionService {

    SolicitudDotacionDTO crearSolicitudDotacion(SolicitudDotacionCreateDTO dto);

    SolicitudDotacionDTO derivarAUbm(Integer idSolicitudDotacion, Integer usuarioDirEducacion);

    SolicitudDotacionDTO dictaminarPorUbm(Integer idSolicitudDotacion, Integer usuarioUbm, boolean aprobado);

    SolicitudDotacionDTO rechazarSolicitudDotacion(Integer idSolicitudDotacion, DotacionRechazoDTO dto);

    SolicitudDotacionDTO aprobarYRegistrarDotacion(Integer idSolicitudDotacion, DotacionAprobarRegistrarDTO dto);

    SolicitudDotacionDTO confirmarRecepcionDirector(Integer idSolicitudDotacion, DotacionConfirmarRecepcionDTO dto);

    SolicitudDotacionDTO validarActaUbm(Integer idSolicitudDotacion, DotacionValidarActaDTO dto);

    DotacionActaFirmadaArchivoDTO obtenerActaFirmada(Integer idSolicitudDotacion);

    byte[] generarPdfActaDotacion(Integer idSolicitudDotacion);

    List<SolicitudDotacionDTO> listarPorUnidadEducativa(Integer idUe);

    List<SolicitudDotacionDTO> listarPorEstado(Integer estadoFlujo);

    List<SolicitudDotacionDTO> listarTodas();

    List<SolicitudDotacionDTO> listarConFiltros(Integer usuarioSolicitante, Integer tipoOrigen, Integer estado, Integer idUe, Integer idSie, java.time.LocalDateTime desde, java.time.LocalDateTime hasta);

    SolicitudDotacionDTO crearDotacionOficio(SolicitudDotacionCreateDTO dto);
}

