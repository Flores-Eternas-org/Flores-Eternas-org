package flores.eternas.backend;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.dto.TiendaEstadoDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.CategoriaRamo;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.repository.CategoriaRamoRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.services.PedidoService;
import flores.eternas.backend.services.TiendaService;

@SpringBootTest
@ActiveProfiles("test")
class PausaVentasIntegrationTest {

    @Autowired
    private TiendaService tiendaService;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private CategoriaRamoRepository categoriaRamoRepository;

    @Autowired
    private RamoRepository ramoRepository;

    private Ramo ramo;

    @BeforeEach
    void setUp() {
        tiendaService.cambiarVentas(true, null);

        CategoriaRamo categoria = new CategoriaRamo();
        categoria.setDescripcionCategoriaRamo("CategoriaTestPausa");
        categoria = categoriaRamoRepository.save(categoria);

        ramo = new Ramo();
        ramo.setNombreRamo("Ramo Test Pausa");
        ramo.setPrecioRamo(new BigDecimal("50000"));
        ramo.setStock(10);
        ramo.setDisponible(true);
        ramo.setCategoriaRamo(categoria);
        ramo = ramoRepository.save(ramo);
    }

    @AfterEach
    void tearDown() {
        tiendaService.cambiarVentas(true, null);
    }

    private PedidoRequestDTO request() {
        PedidoRequestDTO request = new PedidoRequestDTO();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente("pausa@test.com");
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setTelefonoCliente("3001234567");
        request.setCiudad("Palmira");
        request.setRegion("Valle del Cauca");
        request.setFechaEntrega(LocalDate.now().plusDays(1));
        request.setTipoPedido("CATALOGO");
        PedidoRequestDTO.ItemPedidoDTO item = new PedidoRequestDTO.ItemPedidoDTO();
        item.setIdRamo(ramo.getId());
        item.setCantidad(1);
        request.setItems(List.of(item));
        request.setTipoEntrega("RETIRO");
        request.setAceptaTratamientoDatos(true);
        return request;
    }

    @Test
    void pausarVentasBloqueaNuevosPedidos() {
        TiendaEstadoDTO pausado = tiendaService.cambiarVentas(false, "Cerrado por descanso");
        assertFalse(pausado.isVentasActivas());
        assertNotNull(pausado.getMensajePausa());

        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> pedidoService.crearPedidoPendiente(request()));
        assertTrue(ex.getMessage().contains("Cerrado por descanso"));

        tiendaService.cambiarVentas(true, null);
        assertNotNull(pedidoService.crearPedidoPendiente(request()));
    }
}
