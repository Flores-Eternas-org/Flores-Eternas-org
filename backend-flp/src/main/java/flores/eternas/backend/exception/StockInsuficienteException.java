package flores.eternas.backend.exception;

import java.util.List;

/**
 * Excepción lanzada cuando no hay stock vendible suficiente para reservar un pedido.
 * @author santiago
 */
public class StockInsuficienteException extends RuntimeException {

    public static final String CODIGO = "STOCK_INSUFICIENTE";
    public static final String MENSAJE = "Algunos ramos ya no están disponibles en la cantidad solicitada.";

    private final List<DetalleStockInsuficiente> detalles;

    public StockInsuficienteException(List<DetalleStockInsuficiente> detalles) {
        super(MENSAJE);
        this.detalles = detalles;
    }

    public List<DetalleStockInsuficiente> getDetalles() {
        return detalles;
    }

    /**
     * Detalle de un ramo sin stock suficiente.
     * @author santiago
     */
    public static class DetalleStockInsuficiente {
        private final Long ramoId;
        private final String nombre;
        private final int solicitado;
        private final int disponible;

        public DetalleStockInsuficiente(Long ramoId, String nombre, int solicitado, int disponible) {
            this.ramoId = ramoId;
            this.nombre = nombre;
            this.solicitado = solicitado;
            this.disponible = disponible;
        }

        public Long getRamoId() { return ramoId; }
        public String getNombre() { return nombre; }
        public int getSolicitado() { return solicitado; }
        public int getDisponible() { return disponible; }
    }
}
