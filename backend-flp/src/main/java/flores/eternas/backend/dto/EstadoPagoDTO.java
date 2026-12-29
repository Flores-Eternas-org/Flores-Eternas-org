package flores.eternas.backend.dto;

import java.math.BigDecimal;

/**
 * Estado de pago de un pedido para la página de resultado.
 * @author santiago
 */
public class EstadoPagoDTO {

    private Long pedidoId;
    private String estado;
    private String estadoTransaccion;
    private BigDecimal total;
    private BigDecimal montoPagado;
    private BigDecimal montoPendiente;
    private boolean requiereRevision;
    private String notaRevision;

    public Long getPedidoId() { return pedidoId; }
    public void setPedidoId(Long pedidoId) { this.pedidoId = pedidoId; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getEstadoTransaccion() { return estadoTransaccion; }
    public void setEstadoTransaccion(String estadoTransaccion) { this.estadoTransaccion = estadoTransaccion; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public BigDecimal getMontoPagado() { return montoPagado; }
    public void setMontoPagado(BigDecimal montoPagado) { this.montoPagado = montoPagado; }
    public BigDecimal getMontoPendiente() { return montoPendiente; }
    public void setMontoPendiente(BigDecimal montoPendiente) { this.montoPendiente = montoPendiente; }
    public boolean isRequiereRevision() { return requiereRevision; }
    public void setRequiereRevision(boolean requiereRevision) { this.requiereRevision = requiereRevision; }
    public String getNotaRevision() { return notaRevision; }
    public void setNotaRevision(String notaRevision) { this.notaRevision = notaRevision; }
}
