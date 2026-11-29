package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienUpdateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CustodioReporteDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DenunciaPublicaCreateDTO;

import java.util.List;

public interface CatalogoActivoService {

    CatalogoBienDTO registrarItemCatalogo(CatalogoBienCreateDTO dto);

    List<CatalogoBienDTO> listarCatalogoActivo();

    List<CatalogoBienDTO> listarCatalogo(boolean incluirInactivos);

    CatalogoBienDTO actualizarItemCatalogo(Integer idCatalogo, CatalogoBienUpdateDTO dto);

    CatalogoBienDTO darBajaItemCatalogo(Integer idCatalogo, Integer usuarioModificacion);

    CatalogoBienDTO reactivarItemCatalogo(Integer idCatalogo, Integer usuarioModificacion);

    ActivoFijoDTO registrarActivoIndividual(ActivoFijoCreateDTO dto);

    List<ActivoFijoDTO> listarTodosActivos();

    List<ActivoFijoDTO> listarPorAmbiente(Integer idAmbiente);

    List<ActivoFijoDTO> listarPorInfraestructura(Integer idSieInfraestructura);

    List<ActivoFijoDTO> listarPorUnidadEducativa(Integer idUe);

    List<ActivoFijoDTO> listarActivosParaDirector(Integer idDirector);

    ActivoFijoDTO actualizarEstadoFisico(Integer idActivo, Integer nuevoEstadoFisico, Integer usuarioModificacion);

    ActivoFijoDTO cambiarOperatividad(Integer idActivo, Boolean esOperativo, Integer usuarioModificacion);

    ActivoFijoDTO actualizarEstadoActivo(Integer idActivo, bo.gob.lapaz.geopatedu.inventario.dto.ActualizarEstadoActivoDTO dto);

    ActivoFijoDTO gestionarActivoEnAula(Integer idActivo, bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO dto);

    ActivoFijoDTO consultarPublicoPorCodigo(String codigoPatrimonial);

    void reportarAnomaliaPublica(DenunciaPublicaCreateDTO dto);

    DeficitMobiliarioDTO calcularDeficitPorInfraestructura(Integer idSieInfraestructura);

    List<DeficitMobiliarioDTO> listarDeficitTodosEdificios();

    bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO obtenerResumenInventarioSigPredio(Integer idSieInfraestructura);

    List<bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO> listarResumenInventarioSigTodosPredios();

    List<CustodioReporteDTO> listarCustodiosParaReporte(Integer idUsuarioSolicitante);

    byte[] generarPdfReporteAsignacionesFuncionario(Integer idUsuarioCustodio, Integer idUsuarioSolicitante);

    bo.gob.lapaz.geopatedu.inventario.dto.ResultadoImpresionEtiquetasA4DTO generarPdfEtiquetasMasivasA4(
            bo.gob.lapaz.geopatedu.inventario.dto.ImpresionEtiquetasA4RequestDTO request,
            Integer idUsuarioOperador,
            String ipOrigen);
}

