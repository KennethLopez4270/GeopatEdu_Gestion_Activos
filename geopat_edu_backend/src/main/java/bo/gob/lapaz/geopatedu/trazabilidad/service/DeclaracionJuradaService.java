package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.CierreSelladoDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;

import java.util.List;

public interface DeclaracionJuradaService {

    DeclaracionJuradaDTO emitirDeclaracionJurada(DeclaracionJuradaCreateDTO dto);

    DeclaracionJuradaDTO registrarDocumentoSellado(Integer idDeclaracion, CierreSelladoDeclaracionDTO dto);

    DeclaracionJuradaDTO verificarPorUuid(String codigoVerificacionUuid);

    List<DeclaracionJuradaDTO> listarPorInfraestructura(Integer idSieInfraestructura);

    List<DeclaracionJuradaDTO> listarSelladasPorInfraestructura(Integer idSieInfraestructura);

    byte[] obtenerPdfOriginal(Integer idDeclaracion);

    byte[] obtenerPdfSellado(Integer idDeclaracion);

    byte[] obtenerPdfSellado(Integer idDeclaracion, Integer idOperador);

    List<DeclaracionJuradaDTO> listarTodasDeclaraciones(Integer idUe);

    DeclaracionJuradaDTO generarCierreGestionAnual(bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO dto);

    byte[] descargarPdfCartaCierre(Integer idDeclaracion);

    DeclaracionJuradaDTO subirPdfSelladoCierre(Integer idDeclaracion, byte[] archivoPdf, Integer idUsuario);

    DeclaracionJuradaDTO validarCierreUbm(Integer idDeclaracion, bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO dto);

    DeclaracionJuradaDTO contrafirmarDeclaracionUbm(Integer idDeclaracion, bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO dto, byte[] archivoContrafirmaPdf);

    bo.gob.lapaz.geopatedu.trazabilidad.dto.CuadreInventarioEdificioDTO obtenerCuadreInventarioEdificio(Integer idSieInfraestructura, Integer gestion);

    bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenCumplimientoGestionDTO obtenerCumplimientoPorGestion(Integer gestion, Integer idUsuarioOperador);

    bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO enviarRecordatorioDeclaracion(Integer idUe, Integer gestion, Integer idUsuarioUbm);
}

