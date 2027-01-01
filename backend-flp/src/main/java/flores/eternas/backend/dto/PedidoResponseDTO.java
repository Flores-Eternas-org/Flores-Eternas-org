package flores.eternas.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PedidoResponseDTO {

    private Long id;
    private BigDecimal total;
    private BigDecimal montoPagado;
    private BigDecimal montoPendiente;
    private String estado;
    private String tipoPedido;
    private LocalDate fechaEntrega;
    private LocalDateTime fechaCreacion;
    private String mensaje;
    private String nombreCliente;
    private String emailCliente;
    private String direccionEntrega;
    private String ciudad;
    private String region;
    private String pagoToken;
    private boolean requiereRevision;
    private String notaRevision;
    private BigDecimal subtotal;
    private BigDecimal descuento;
    private BigDecimal porcentajeDescuento;
    private BigDecimal costoEnvio;
    private String tipoEntrega;
    private String barrioEntrega;
    private Boolean aceptaTratamientoDatos;
    private LocalDateTime fechaAceptacionDatos;
    private List<ItemPedidoDTO> items;

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getDescuento() { return descuento; }
    public void setDescuento(BigDecimal descuento) { this.descuento = descuento; }
    public BigDecimal getPorcentajeDescuento() { return porcentajeDescuento; }
    public void setPorcentajeDescuento(BigDecimal porcentajeDescuento) { this.porcentajeDescuento = porcentajeDescuento; }
    public BigDecimal getCostoEnvio() { return costoEnvio; }
    public void setCostoEnvio(BigDecimal costoEnvio) { this.costoEnvio = costoEnvio; }
    public String getTipoEntrega() { return tipoEntrega; }
    public void setTipoEntrega(String tipoEntrega) { this.tipoEntrega = tipoEntrega; }
    public String getBarrioEntrega() { return barrioEntrega; }
    public void setBarrioEntrega(String barrioEntrega) { this.barrioEntrega = barrioEntrega; }
    public Boolean getAceptaTratamientoDatos() { return aceptaTratamientoDatos; }
    public void setAceptaTratamientoDatos(Boolean aceptaTratamientoDatos) { this.aceptaTratamientoDatos = aceptaTratamientoDatos; }
    public LocalDateTime getFechaAceptacionDatos() { return fechaAceptacionDatos; }
    public void setFechaAceptacionDatos(LocalDateTime fechaAceptacionDatos) { this.fechaAceptacionDatos = fechaAceptacionDatos; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public BigDecimal getMontoPagado() { return montoPagado; }
    public void setMontoPagado(BigDecimal montoPagado) { this.montoPagado = montoPagado; }
    public BigDecimal getMontoPendiente() { return montoPendiente; }
    public void setMontoPendiente(BigDecimal montoPendiente) { this.montoPendiente = montoPendiente; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getTipoPedido() { return tipoPedido; }
    public void setTipoPedido(String tipoPedido) { this.tipoPedido = tipoPedido; }
    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDate fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public String getNombreCliente() { return nombreCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }
    public String getEmailCliente() { return emailCliente; }
    public void setEmailCliente(String emailCliente) { this.emailCliente = emailCliente; }
    public String getDireccionEntrega() { return direccionEntrega; }
    public void setDireccionEntrega(String direccionEntrega) { this.direccionEntrega = direccionEntrega; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getPagoToken() { return pagoToken; }
    public void setPagoToken(String pagoToken) { this.pagoToken = pagoToken; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public boolean isRequiereRevision() { return requiereRevision; }
    public void setRequiereRevision(boolean requiereRevision) { this.requiereRevision = requiereRevision; }
    public String getNotaRevision() { return notaRevision; }
    public void setNotaRevision(String notaRevision) { this.notaRevision = notaRevision; }
    public List<ItemPedidoDTO> getItems() { return items; }
    public void setItems(List<ItemPedidoDTO> items) { this.items = items; }

    public static class ItemPedidoDTO {
        private String nombreRamo;
        private Integer cantidad;
        private BigDecimal precioUnitario;
        private String tipoFlor;
        private String colorFlor;
        private String colorRamo;
        private String adicionesJson;
        private List<AdicionPedidoDTO> adiciones;
        private List<ComposicionRamoDTO> flores;

        public String getNombreRamo() { return nombreRamo; }
        public void setNombreRamo(String nombreRamo) { this.nombreRamo = nombreRamo; }
        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
        public BigDecimal getPrecioUnitario() { return precioUnitario; }
        public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
        public String getTipoFlor() { return tipoFlor; }
        public void setTipoFlor(String tipoFlor) { this.tipoFlor = tipoFlor; }
        public String getColorFlor() { return colorFlor; }
        public void setColorFlor(String colorFlor) { this.colorFlor = colorFlor; }
        public String getColorRamo() { return colorRamo; }
        public void setColorRamo(String colorRamo) { this.colorRamo = colorRamo; }
        public String getAdicionesJson() { return adicionesJson; }
        public void setAdicionesJson(String adicionesJson) { this.adicionesJson = adicionesJson; }
        public List<AdicionPedidoDTO> getAdiciones() { return adiciones; }
        public void setAdiciones(List<AdicionPedidoDTO> adiciones) { this.adiciones = adiciones; }
        public List<ComposicionRamoDTO> getFlores() { return flores; }
        public void setFlores(List<ComposicionRamoDTO> flores) { this.flores = flores; }
    }

    public static class AdicionPedidoDTO {
        private String nombre;
        private Integer cantidad;
        private BigDecimal precioUnitario;
        private BigDecimal subtotal;

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
        public BigDecimal getPrecioUnitario() { return precioUnitario; }
        public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    }
}
