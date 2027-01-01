package flores.eternas.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.DescuentoDTO;
import flores.eternas.backend.dto.DomicilioGratisDTO;
import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.CategoriaRamo;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.ZonaEnvio;
import flores.eternas.backend.repository.CategoriaRamoRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.repository.ZonaEnvioRepository;
import flores.eternas.backend.services.PedidoService;
import flores.eternas.backend.services.PromocionService;

@SpringBootTest
@ActiveProfiles("test")
class PromocionYEnvioIntegrationTest {

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private PromocionService promocionService;

    @Autowired
    private ZonaEnvioRepository zonaEnvioRepository;

    @Autowired
    private CategoriaRamoRepository categoriaRamoRepository;

    @Autowired
    private RamoRepository ramoRepository;

    private Ramo ramo;
    private ZonaEnvio zona;
    private Long descuentoId;
    private Long domicilioGratisId;

    @BeforeEach
    void setUp() {
        CategoriaRamo categoria = new CategoriaRamo();
        categoria.setDescripcionCategoriaRamo("CategoriaTestPromo");
        categoria = categoriaRamoRepository.save(categoria);

        ramo = new Ramo();
        ramo.setNombreRamo("Ramo Test Promo");
        ramo.setPrecioRamo(new BigDecimal("100000"));
        ramo.setStock(50);
        ramo.setDisponible(true);
        ramo.setCategoriaRamo(categoria);
        ramo = ramoRepository.save(ramo);

        zona = new ZonaEnvio();
        zona.setBarrio("BarrioTestPromo");
        zona.setCiudad("Palmira");
        zona.setPrecioDomicilio(new BigDecimal("5000"));
        zona.setActivo(true);
        zona = zonaEnvioRepository.save(zona);
    }

    @AfterEach
    void tearDown() {
        if (descuentoId != null) {
            promocionService.eliminarDescuento(descuentoId);
            descuentoId = null;
        }
        if (domicilioGratisId != null) {
            promocionService.eliminarDomicilioGratis(domicilioGratisId);
            domicilioGratisId = null;
        }
        if (zona != null && zona.getId() != null) {
            zonaEnvioRepository.deleteById(zona.getId());
        }
    }

    private PedidoRequestDTO crearRequest(String tipoEntrega, String ciudad, String barrio, Boolean acepta) {
        PedidoRequestDTO request = new PedidoRequestDTO();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente("promo@test.com");
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setTelefonoCliente("3001234567");
        request.setCiudad(ciudad);
        request.setRegion("Valle del Cauca");
        request.setFechaEntrega(LocalDate.now().plusDays(1));
        request.setTipoPedido("CATALOGO");

        PedidoRequestDTO.ItemPedidoDTO item = new PedidoRequestDTO.ItemPedidoDTO();
        item.setIdRamo(ramo.getId());
        item.setCantidad(1);
        request.setItems(List.of(item));

        request.setTipoEntrega(tipoEntrega);
        request.setBarrioEntrega(barrio);
        request.setAceptaTratamientoDatos(acepta);
        return request;
    }

    private DescuentoDTO activarDescuentoHoy(int porcentaje) {
        LocalDate hoy = LocalDate.now();
        DescuentoDTO dto = new DescuentoDTO();
        dto.setPorcentaje(BigDecimal.valueOf(porcentaje));
        dto.setFechaInicio(hoy);
        dto.setFechaFin(hoy);
        dto.setActivo(true);
        dto.setDescripcion("Test promocion");
        DescuentoDTO creado = promocionService.crearDescuento(dto);
        descuentoId = creado.getId();
        return creado;
    }

    @Test
    void domicilioConDescuentoYAceptacionCalculaTotales() {
        activarDescuentoHoy(10);

        Pedido pedido = pedidoService.crearPedidoPendiente(
                crearRequest("DOMICILIO", "Palmira", "BarrioTestPromo", true));

        assertEquals(0, new BigDecimal("100000").compareTo(pedido.getSubtotal()));
        assertEquals(0, new BigDecimal("10000").compareTo(pedido.getDescuento()));
        assertEquals(0, new BigDecimal("5000").compareTo(pedido.getCostoEnvio()));
        assertEquals(0, new BigDecimal("95000").compareTo(pedido.getTotalPedido()));
        assertEquals("DOMICILIO", pedido.getTipoEntrega());
        assertEquals("BarrioTestPromo", pedido.getBarrioEntrega());
        assertEquals(Boolean.TRUE, pedido.getAceptaTratamientoDatos());
        assertNotNull(pedido.getFechaAceptacionDatos());
    }

    @Test
    void domicilioGratisNoCobraEnvio() {
        LocalDate hoy = LocalDate.now();
        DomicilioGratisDTO dto = new DomicilioGratisDTO();
        dto.setFechaInicio(hoy);
        dto.setFechaFin(hoy);
        dto.setActivo(true);
        dto.setDescripcion("Envio gratis test");
        domicilioGratisId = promocionService.crearDomicilioGratis(dto).getId();

        Pedido pedido = pedidoService.crearPedidoPendiente(
                crearRequest("DOMICILIO", "Palmira", "BarrioTestPromo", true));

        assertEquals(0, BigDecimal.ZERO.compareTo(pedido.getCostoEnvio()));
        assertEquals(0, new BigDecimal("100000").compareTo(pedido.getTotalPedido()));
    }

    @Test
    void retiroEnLocalNoCobraEnvio() {
        Pedido pedido = pedidoService.crearPedidoPendiente(
                crearRequest("RETIRO", "Palmira", null, true));

        assertEquals(0, BigDecimal.ZERO.compareTo(pedido.getCostoEnvio()));
        assertEquals(0, new BigDecimal("100000").compareTo(pedido.getTotalPedido()));
    }

    @Test
    void domicilioFueraDePalmiraEsRechazado() {
        assertThrows(ValidacionException.class, () ->
                pedidoService.crearPedidoPendiente(crearRequest("DOMICILIO", "Cali", "BarrioTestPromo", true)));
    }

    @Test
    void consentimientoRechazadoEsRechazado() {
        assertThrows(ValidacionException.class, () ->
                pedidoService.crearPedidoPendiente(crearRequest("RETIRO", "Palmira", null, false)));
    }

    @Test
    void rangoMayorAUnMesEsRechazado() {
        LocalDate hoy = LocalDate.now();
        DescuentoDTO dto = new DescuentoDTO();
        dto.setPorcentaje(BigDecimal.TEN);
        dto.setFechaInicio(hoy);
        dto.setFechaFin(hoy.plusDays(31));
        dto.setActivo(true);
        assertThrows(ValidacionException.class, () -> promocionService.crearDescuento(dto));
    }
}
