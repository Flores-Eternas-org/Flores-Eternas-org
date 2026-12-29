package flores.eternas.backend.exception;

import java.math.BigDecimal;
import java.util.List;

import flores.eternas.backend.model.enums.UnidadMedida;

/**
 * Excepción lanzada cuando no hay stock vendible suficiente para reservar un pedido.
 * Cubre conflictos de ramos terminados y de insumos del inventario.
 * @author santiago
 */
public class StockInsuficienteException extends RuntimeException {

    public static final String CODIGO = "STOCK_INSUFICIENTE";
    public static final String MENSAJE = "Algunos productos ya no están disponibles en la cantidad solicitada.";

    private final List<DetalleStockInsuficiente> detalles;

    public StockInsuficienteException(List<DetalleStockInsuficiente> detalles) {
        super(MENSAJE);
        this.detalles = detalles;
    }

    public List<DetalleStockInsuficiente> getDetalles() {
        return detalles;
    }

    /**
     * Detalle de un ramo o insumo sin stock suficiente.
     * @author santiago
     */
    public static class DetalleStockInsuficiente {
        private final String recurso;
        private final Long ramoId;
        private final Long inventarioId;
        private final String nombre;
        private final Number solicitado;
        private final Number disponible;
        private final String unidadMedida;

        public DetalleStockInsuficiente(Long ramoId, String nombre, int solicitado, int disponible) {
            this.recurso = "RAMO";
            this.ramoId = ramoId;
            this.inventarioId = null;
            this.nombre = nombre;
            this.solicitado = solicitado;
            this.disponible = disponible;
            this.unidadMedida = null;
        }

        private DetalleStockInsuficiente(String recurso, Long ramoId, Long inventarioId, String nombre,
                                         Number solicitado, Number disponible, String unidadMedida) {
            this.recurso = recurso;
            this.ramoId = ramoId;
            this.inventarioId = inventarioId;
            this.nombre = nombre;
            this.solicitado = solicitado;
            this.disponible = disponible;
            this.unidadMedida = unidadMedida;
        }

        public static DetalleStockInsuficiente deRamo(Long ramoId, String nombre, int solicitado, int disponible) {
            return new DetalleStockInsuficiente("RAMO", ramoId, null, nombre, solicitado, disponible, null);
        }

        public static DetalleStockInsuficiente deInsumo(Long inventarioId, String nombre,
                                                         BigDecimal solicitado, BigDecimal disponible,
                                                         UnidadMedida unidadMedida) {
            return new DetalleStockInsuficiente("INSUMO", null, inventarioId, nombre,
                    solicitado, disponible, unidadMedida != null ? unidadMedida.name() : null);
        }

        public String getRecurso() { return recurso; }
        public Long getRamoId() { return ramoId; }
        public Long getInventarioId() { return inventarioId; }
        public String getNombre() { return nombre; }
        public Number getSolicitado() { return solicitado; }
        public Number getDisponible() { return disponible; }
        public String getUnidadMedida() { return unidadMedida; }
    }
}
