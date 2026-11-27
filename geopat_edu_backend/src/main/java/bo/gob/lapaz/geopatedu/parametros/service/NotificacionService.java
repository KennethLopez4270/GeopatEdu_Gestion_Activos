package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;

import java.util.List;

public interface NotificacionService {

    void crearNotificacion(NotificacionCreateDTO dto);

    List<NotificacionDTO> obtenerAlertasPorUsuario(Integer usuarioDestino, Integer rolDestino);

    long contarNoLeidas(Integer usuarioDestino, Integer rolDestino);

    void marcarComoLeida(Integer idNotificacion);

    void marcarComoLeida(Integer idNotificacion, Integer idOperador, Integer rolOperador);

    int marcarTodasComoLeidas(Integer usuarioDestino, Integer rolDestino);
}

