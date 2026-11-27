package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.migracion.dto.ActivoHistoricoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.RegistroHistoricoActivoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ResumenCargaHistoricaDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.VinculacionHistoricaCreateDTO;

import java.util.List;

public interface MigracionHistoricaService {

    ResumenCargaHistoricaDTO procesarLoteHistorico(LoteHistoricoCreateDTO dto);

    ActivoHistoricoDTO vincularConActivoOficial(VinculacionHistoricaCreateDTO dto);

    List<RegistroHistoricoActivoDTO> buscarPorCodigoAntiguo(String valorCodigo);

    default List<RegistroHistoricoActivoDTO> buscarPorCodigoAntiguo(String valorCodigo, Integer idOperador) {
        return buscarPorCodigoAntiguo(valorCodigo);
    }

    List<RegistroHistoricoActivoDTO> listarPorLoteCustodio(Integer idHistoricoCustodio);

    default List<RegistroHistoricoActivoDTO> listarPorLoteCustodio(Integer idHistoricoCustodio, Integer idOperador) {
        return listarPorLoteCustodio(idHistoricoCustodio);
    }

    List<ResumenCargaHistoricaDTO> listarLotesPorCodigoSie(String codigoSie);

    default List<ResumenCargaHistoricaDTO> listarLotesPorCodigoSie(String codigoSie, Integer idOperador) {
        return listarLotesPorCodigoSie(codigoSie);
    }

    List<ResumenCargaHistoricaDTO> listarTodosLotes();

    default List<ResumenCargaHistoricaDTO> listarTodosLotes(Integer idOperador) {
        return listarTodosLotes();
    }

    ResumenCargaHistoricaDTO darVistoBuenoDirector(Integer idHistoricoCustodio, Integer usuarioDirector);

    List<RegistroHistoricoActivoDTO> actualizarItemsLote(Integer idHistoricoCustodio, List<RegistroHistoricoActivoDTO> items);

    default List<RegistroHistoricoActivoDTO> actualizarItemsLote(Integer idHistoricoCustodio, List<RegistroHistoricoActivoDTO> items, Integer idOperador) {
        return actualizarItemsLote(idHistoricoCustodio, items);
    }

    ResumenCargaHistoricaDTO observarLoteDirector(Integer idHistoricoCustodio, Integer usuarioDirector, String motivoObservacion);

    RegistroHistoricoActivoDTO actualizarItemHistorico(Integer idHistoricoActivo, bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO dto);

    default RegistroHistoricoActivoDTO actualizarItemHistorico(Integer idHistoricoActivo, bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO dto, Integer idOperador) {
        return actualizarItemHistorico(idHistoricoActivo, dto);
    }

    ActivoHistoricoDTO homologarItemHistorico(bo.gob.lapaz.geopatedu.migracion.dto.HomologacionItemDTO dto);

    ResumenCargaHistoricaDTO darVistoBuenoUbmLote(Integer idHistoricoCustodio, Integer usuarioUbm);

    ResumenCargaHistoricaDTO observarLoteUbm(Integer idHistoricoCustodio, Integer usuarioUbm, String motivoObservacion);

    ResumenCargaHistoricaDTO rechazarLoteUbm(Integer idHistoricoCustodio, Integer usuarioUbm, String motivoRechazo);
}

