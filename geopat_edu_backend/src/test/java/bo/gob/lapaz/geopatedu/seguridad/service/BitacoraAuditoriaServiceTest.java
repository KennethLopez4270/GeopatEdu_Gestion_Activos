package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.BitacoraAuditoria;
import bo.gob.lapaz.geopatedu.seguridad.repository.BitacoraAuditoriaRepository;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BitacoraAuditoriaServiceTest {

    @Mock
    private BitacoraAuditoriaRepository bitacoraAuditoriaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private BitacoraAuditoriaServiceImpl bitacoraAuditoriaService;

    private BitacoraAuditoria log1;

    @BeforeEach
    void setUp() {
        log1 = new BitacoraAuditoria(1, 10, "INICIO_SESION", "192.168.1.1", "-16.50,-68.15", "uuid-123", LocalDateTime.now());
    }

    @Test
    void testRegistrarEvento() {
        BitacoraCreateDTO dto = BitacoraCreateDTO.builder()
                .idUsuario(10)
                .accionRealizada("INICIO_SESION")
                .ipOrigen("192.168.1.1")
                .coordenadasGps("-16.50,-68.15")
                .codigoUuidRespaldo("uuid-123")
                .build();

        when(bitacoraAuditoriaRepository.save(any(BitacoraAuditoria.class))).thenReturn(log1);

        BitacoraDTO result = bitacoraAuditoriaService.registrarEvento(dto);

        assertNotNull(result);
        assertEquals(1, result.getIdLog());
        assertEquals("INICIO_SESION", result.getAccionRealizada());

        ArgumentCaptor<BitacoraAuditoria> captor = ArgumentCaptor.forClass(BitacoraAuditoria.class);
        verify(bitacoraAuditoriaRepository).save(captor.capture());
        assertEquals(10, captor.getValue().getIdUsuario());
        assertNotNull(captor.getValue().getFechaHora());
    }

    @Test
    void testListarTodo() {
        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(List.of(log1));

        List<BitacoraDTO> result = bitacoraAuditoriaService.listarTodo();

        assertEquals(1, result.size());
        assertEquals("INICIO_SESION", result.get(0).getAccionRealizada());
    }

    @Test
    void testListarPorUsuario() {
        when(bitacoraAuditoriaRepository.findByIdUsuarioOrderByFechaHoraDesc(10)).thenReturn(List.of(log1));

        List<BitacoraDTO> result = bitacoraAuditoriaService.listarPorUsuario(10);

        assertEquals(1, result.size());
        assertEquals(10, result.get(0).getIdUsuario());
    }

    @Test
    void testBuscarPorUuid() {
        when(bitacoraAuditoriaRepository.findByCodigoUuidRespaldo("uuid-123")).thenReturn(Optional.of(log1));

        BitacoraDTO result = bitacoraAuditoriaService.buscarPorUuid("uuid-123");

        assertNotNull(result);
        assertEquals("uuid-123", result.getCodigoUuidRespaldo());
    }

    @Test
    void testBuscarPorUuidNotFound() {
        when(bitacoraAuditoriaRepository.findByCodigoUuidRespaldo("uuid-999")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> bitacoraAuditoriaService.buscarPorUuid("uuid-999"));
    }
}

