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

    List<RegistroHistoricoActivoDTO> listarPorLoteCustodio(Integer idHistoricoCustodio);

    List<ResumenCargaHistoricaDTO> listarLotesPorCodigoSie(String codigoSie);

    List<ResumenCargaHistoricaDTO> listarTodosLotes();

    ResumenCargaHistoricaDTO darVistoBuenoDirector(Integer idHistoricoCustodio, Integer usuarioDirector);

    List<RegistroHistoricoActivoDTO> actualizarItemsLote(Integer idHistoricoCustodio, List<RegistroHistoricoActivoDTO> items);

    ResumenCargaHistoricaDTO observarLoteDirector(Integer idHistoricoCustodio, Integer usuarioDirector, String motivoObservacion);

    RegistroHistoricoActivoDTO actualizarItemHistorico(Integer idHistoricoActivo, bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO dto);

    ActivoHistoricoDTO homologarItemHistorico(bo.gob.lapaz.geopatedu.migracion.dto.HomologacionItemDTO dto);

    ResumenCargaHistoricaDTO darVistoBuenoUbmLote(Integer idHistoricoCustodio, Integer usuarioUbm);
}

