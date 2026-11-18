package bo.gob.lapaz.geopatedu.inventario.util;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

@Slf4j
public final class TrasladoActivoValidator {

    private TrasladoActivoValidator() {
    }

    /**
     * Valida reglas de negocio para el traslado / reubicación de un activo fijo a un ambiente destino:
     * 1. Activo congelado por trámite de baja o con marca de baja lógica.
     * 2. Compatibilidad pedagógica de nivel educativo (Nivel Inicial no puede reubicarse a Nivel Secundario).
     *
     * @param activo Activo fijo a evaluar
     * @param destino Ambiente escolar de destino
     * @param usarIllegalStateParaCongelado true para lanzar IllegalStateException si está congelado (compatibilidad con trazabilidad)
     */
    public static void validarTrasladoActivo(ActivoFijo activo, Ambiente destino, boolean usarIllegalStateParaCongelado) {
        if (activo == null || destino == null) {
            return;
        }

        // Regla HU-10: Congelamiento por baja o activo dado de baja lógica
        if ((activo.getEstadoLegal() != null && activo.getEstadoLegal() == 3) || Boolean.TRUE.equals(activo.getMarcaBaja())) {
            String cod = activo.getCodigoPatrimonial() != null ? activo.getCodigoPatrimonial() : String.valueOf(activo.getIdActivo());
            log.warn("Traslado denegado: El activo {} se encuentra congelado por trámite de baja o dado de baja", cod);
            String mensaje = "El activo " + cod + " se encuentra congelado por trámite de baja";
            if (usarIllegalStateParaCongelado) {
                throw new IllegalStateException(mensaje);
            } else {
                throw new IllegalArgumentException(mensaje);
            }
        }

        // Regla HU-10: Compatibilidad de nivel pedagógico (Inicial a Secundario)
        CatalogoBien cat = activo.getCatalogoBien();
        if (cat != null && Objects.equals(cat.getNivelRecomendado(), 1) && Objects.equals(destino.getNivelEscolar(), 3)) {
            String cod = activo.getCodigoPatrimonial() != null ? activo.getCodigoPatrimonial() : String.valueOf(activo.getIdActivo());
            log.warn("Incompatibilidad pedagógica detectada en traslado de activo {}", cod);
            throw new IllegalArgumentException("Incompatibilidad de nivel: No se permite trasladar mobiliario de Nivel Inicial a Nivel Secundario");
        }
    }

    /**
     * Valida traslado lanzando IllegalArgumentException en caso de infracción.
     *
     * @param activo Activo fijo a evaluar
     * @param destino Ambiente escolar de destino
     */
    public static void validarTrasladoActivo(ActivoFijo activo, Ambiente destino) {
        validarTrasladoActivo(activo, destino, false);
    }
}
