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

    default DotacionActaFirmadaArchivoDTO obtenerActaFirmada(Integer idSolicitudDotacion, Integer idOperador) {
        return obtenerActaFirmada(idSolicitudDotacion);
    }

    byte[] generarPdfActaDotacion(Integer idSolicitudDotacion);

    default byte[] generarPdfActaDotacion(Integer idSolicitudDotacion, Integer idOperador) {
        return generarPdfActaDotacion(idSolicitudDotacion);
    }

    List<SolicitudDotacionDTO> listarPorUnidadEducativa(Integer idUe);

    default List<SolicitudDotacionDTO> listarPorUnidadEducativa(Integer idUe, Integer idOperador) {
        return listarPorUnidadEducativa(idUe);
    }

    List<SolicitudDotacionDTO> listarPorEstado(Integer estadoFlujo);

    default List<SolicitudDotacionDTO> listarPorEstado(Integer estadoFlujo, Integer idOperador) {
        return listarPorEstado(estadoFlujo);
    }

    List<SolicitudDotacionDTO> listarTodas();

    List<SolicitudDotacionDTO> listarConFiltros(Integer usuarioSolicitante, Integer tipoOrigen, Integer estado, Integer idUe, Integer idSie, java.time.LocalDateTime desde, java.time.LocalDateTime hasta);

    default List<SolicitudDotacionDTO> listarConFiltros(Integer usuarioSolicitante, Integer tipoOrigen, Integer estado, Integer idUe, Integer idSie, java.time.LocalDateTime desde, java.time.LocalDateTime hasta, Integer idOperador) {
        return listarConFiltros(usuarioSolicitante, tipoOrigen, estado, idUe, idSie, desde, hasta);
    }

    SolicitudDotacionDTO crearDotacionOficio(SolicitudDotacionCreateDTO dto);
}

