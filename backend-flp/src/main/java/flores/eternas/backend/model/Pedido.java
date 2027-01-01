package flores.eternas.backend.model;

import flores.eternas.backend.model.enums.Estado;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Data
@Entity
@Table(name = "pedido")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@AttributeOverride(name = "id", column = @Column(name = "id_pedido"))
public class Pedido extends AbstractEntity {

    @Column(name = "total_pedido")
    private BigDecimal totalPedido;

    @Column(name = "direccion_entrega")
    private String direccionEntrega;

    private String ciudad;

    private String region;

    @Column(name = "fecha_entrega")
    private LocalDate fechaEntrega;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "id_cliente")
    private Persona cliente;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "id_pago")
    private MetodoPago metodoPago;

    @Column(name = "monto_pagado")
    private BigDecimal montoPagado;

    @Column(name = "tipo_pedido")
    private String tipoPedido;

    @Column(name = "email_cliente")
    private String emailCliente;

    @Enumerated(EnumType.STRING)
    private Estado estado;

    @Column(name = "pago_token", unique = true)
    private String pagoToken;

    @Column(name = "referencia_transaccion")
    private String referenciaTransaccion;

    @Column(name = "id_transaccion")
    private String idTransaccion;

    @Column(name = "estado_transaccion")
    private String estadoTransaccion;

    @Column(name = "requiere_revision")
    private Boolean requiereRevision = false;

    @Column(name = "nota_revision", length = 1000)
    private String notaRevision;

    @Column(name = "monto_esperado_centavos")
    private Long montoEsperadoCentavos;

    @Column(name = "subtotal")
    private BigDecimal subtotal;

    @Column(name = "descuento")
    private BigDecimal descuento;

    @Column(name = "porcentaje_descuento", precision = 5, scale = 2)
    private BigDecimal porcentajeDescuento;

    @Column(name = "costo_envio")
    private BigDecimal costoEnvio;

    @Column(name = "tipo_entrega", length = 20)
    private String tipoEntrega;

    @Column(name = "barrio_entrega", length = 120)
    private String barrioEntrega;

    @Column(name = "acepta_tratamiento_datos")
    private Boolean aceptaTratamientoDatos;

    @Column(name = "fecha_aceptacion_datos")
    private LocalDateTime fechaAceptacionDatos;

    @Column(name = "version_politica_datos", length = 30)
    private String versionPoliticaDatos;
}
