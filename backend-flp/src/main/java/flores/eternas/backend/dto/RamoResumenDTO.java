package flores.eternas.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RamoResumenDTO {

    private Long id;
    private String nombre;
    private String foto;
    private String descripcionCorta;
    private BigDecimal precio;
    private boolean disponible;
    private boolean disponibleEfectivo;
    private Integer stockVendible;
    private LocalDateTime fechaCreacion;

    public RamoResumenDTO() {}

    public RamoResumenDTO(Long id, String nombre, String foto, String descripcionCorta, BigDecimal precio,
                          boolean disponible, LocalDateTime fechaCreacion) {
        this(id, nombre, foto, descripcionCorta, precio, disponible, disponible, null, fechaCreacion);
    }

    public RamoResumenDTO(Long id, String nombre, String foto, String descripcionCorta, BigDecimal precio,
                          boolean disponible, boolean disponibleEfectivo, Integer stockVendible,
                          LocalDateTime fechaCreacion) {
        this.id = id;
        this.nombre = nombre;
        this.foto = foto;
        this.descripcionCorta = descripcionCorta;
        this.precio = precio;
        this.disponible = disponible;
        this.disponibleEfectivo = disponibleEfectivo;
        this.stockVendible = stockVendible;
        this.fechaCreacion = fechaCreacion;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getFoto() { return foto; }
    public void setFoto(String foto) { this.foto = foto; }
    public String getDescripcionCorta() { return descripcionCorta; }
    public void setDescripcionCorta(String descripcionCorta) { this.descripcionCorta = descripcionCorta; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public boolean isDisponible() { return disponible; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }
    public boolean isDisponibleEfectivo() { return disponibleEfectivo; }
    public void setDisponibleEfectivo(boolean disponibleEfectivo) { this.disponibleEfectivo = disponibleEfectivo; }
    public Integer getStockVendible() { return stockVendible; }
    public void setStockVendible(Integer stockVendible) { this.stockVendible = stockVendible; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
