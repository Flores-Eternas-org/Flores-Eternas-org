package flores.eternas.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.CrearPedidoRequest;
import flores.eternas.backend.dto.TipoFlorDTO;
import flores.eternas.backend.dto.TipoFlorPrecioDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.repository.TipoFlorPrecioRepository;
import flores.eternas.backend.repository.TipoFlorRepository;

/**
 * Pruebas de precios por cantidad de flores y su aplicacion en pedidos personalizados.
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class TipoFlorPrecioIntegrationTest {

    @Autowired
    private TipoFlorService tipoFlorService;

    @Autowired
    private FlorService florService;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private TipoFlorRepository tipoFlorRepository;

    @Autowired
    private TipoFlorPrecioRepository tipoFlorPrecioRepository;

    private String sufijo;

    @BeforeEach
    void setUp() {
        sufijo = "-" + System.nanoTime();
    }

    private TipoFlorPrecioDTO precio(int cantidad, String valor) {
        return new TipoFlorPrecioDTO(null, cantidad, new BigDecimal(valor));
    }

    private TipoFlorDTO florDto(String nombre, String precioUnidad, List<TipoFlorPrecioDTO> precios) {
        TipoFlorDTO dto = new TipoFlorDTO();
        dto.setDescripcionFlor(nombre + sufijo);
        dto.setPrecioUnidad(new BigDecimal(precioUnidad));
        dto.setPorcentajePorMayor(new BigDecimal("0.10"));
        dto.setPrecios(precios);
        return dto;
    }

    private CrearPedidoRequest requestPersonalizado(List<CrearPedidoRequest.ItemFlorRequest> flores) {
        CrearPedidoRequest request = new CrearPedidoRequest();
        request.setNombreCliente("Cliente Prueba");
        request.setEmailCliente(null);
        request.setDireccionEntrega("Calle 1 #2-3");
        request.setFechaEntrega(LocalDate.now().plusDays(10).toString());
        request.setFlores(flores);
        return request;
    }

    @Test
    void testCrearFlorConPreciosPorCantidadYListarOrdenado() {
        TipoFlorDTO creada = tipoFlorService.crear(florDto("Rosa", "5000", List.of(
                precio(10, "4500"),
                precio(1, "5000"),
                precio(24, "4000")
        )));

        assertEquals(3, creada.getPrecios().size());
        assertEquals(1, creada.getPrecios().get(0).getCantidad());
        assertEquals(10, creada.getPrecios().get(1).getCantidad());
        assertEquals(24, creada.getPrecios().get(2).getCantidad());
        assertEquals(0, new BigDecimal("4500").compareTo(creada.getPrecios().get(1).getPrecio()));

        TipoFlorDTO porId = tipoFlorService.obtenerPorId(creada.getId());
        assertEquals(3, porId.getPrecios().size());
        List<TipoFlorDTO> publicas = florService.obtenerTiposFlor();
        assertTrue(publicas.stream().anyMatch(
                f -> f.getId().equals(creada.getId()) && f.getPrecios().size() == 3));
    }

    @Test
    void testPedidoPersonalizadoUsaPrecioSegunCantidadYRechazaCantidadNoRegistrada() {
        TipoFlorDTO flor = tipoFlorService.crear(florDto("Rosa", "5000", List.of(
                precio(1, "5000"),
                precio(10, "4500")
        )));

        Pedido pedido = pedidoService.crearPedidoPersonalizadoPendiente(requestPersonalizado(List.of(
                new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 10))));
        assertEquals(0, new BigDecimal("4500").compareTo(pedido.getTotalPedido()));

        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> pedidoService.crearPedidoPersonalizadoPendiente(requestPersonalizado(List.of(
                        new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 3)))));
        assertTrue(ex.getMessage().contains("La cantidad 3 no esta disponible"));
        assertTrue(ex.getMessage().contains("1, 10"));
    }

    @Test
    void testFlorSinPreciosSoloPermiteCantidadUnoYMaximoDosTiposDeFlor() {
        TipoFlorDTO flor = tipoFlorService.crear(florDto("Girasol", "4000", null));

        Pedido pedido = pedidoService.crearPedidoPersonalizadoPendiente(requestPersonalizado(List.of(
                new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 1))));
        assertEquals(0, new BigDecimal("4000").compareTo(pedido.getTotalPedido()));

        assertThrows(ValidacionException.class,
                () -> pedidoService.crearPedidoPersonalizadoPendiente(requestPersonalizado(List.of(
                        new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 3)))));

        TipoFlorDTO flor2 = tipoFlorService.crear(florDto("Tulipan", "4000", List.of(precio(1, "4000"))));
        TipoFlorDTO flor3 = tipoFlorService.crear(florDto("Lirio", "4000", List.of(precio(1, "4000"))));

        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> pedidoService.crearPedidoPersonalizadoPendiente(requestPersonalizado(List.of(
                        new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 1),
                        new CrearPedidoRequest.ItemFlorRequest(flor2.getId(), null, 1),
                        new CrearPedidoRequest.ItemFlorRequest(flor3.getId(), null, 1)))));
        assertTrue(ex.getMessage().contains("2 tipos de flor"));
    }

    @Test
    void testActualizarReemplazaPreciosYListaVaciaVuelveAPrecioUnidad() {
        TipoFlorDTO flor = tipoFlorService.crear(florDto("Rosa", "5000", List.of(
                precio(1, "5000"),
                precio(10, "4500")
        )));

        TipoFlorDTO nuevaVersion = florDto("Rosa", "5000", List.of(precio(5, "4800")));
        TipoFlorDTO actualizada = tipoFlorService.actualizar(flor.getId(), nuevaVersion);
        assertEquals(1, actualizada.getPrecios().size());
        assertEquals(5, actualizada.getPrecios().get(0).getCantidad());

        TipoFlorDTO sinPrecios = florDto("Rosa", "5000", List.of());
        TipoFlorDTO vaciada = tipoFlorService.actualizar(flor.getId(), sinPrecios);
        assertTrue(vaciada.getPrecios().isEmpty());
        assertTrue(tipoFlorPrecioRepository.findByTipoFlorIdOrderByCantidadAsc(flor.getId()).isEmpty());

        Pedido pedido = pedidoService.crearPedidoPersonalizadoPendiente(requestPersonalizado(List.of(
                new CrearPedidoRequest.ItemFlorRequest(flor.getId(), null, 1))));
        assertEquals(0, new BigDecimal("5000").compareTo(pedido.getTotalPedido()));
    }

    @Test
    void testActualizarSinPreciosConservaTablaYRechazaDuplicadosSinPerderla() {
        TipoFlorDTO flor = tipoFlorService.crear(florDto("Rosa", "5000", List.of(
                precio(1, "5000"),
                precio(10, "4500")
        )));

        TipoFlorDTO sinCampoPrecios = florDto("Rosa", "5000", null);
        TipoFlorDTO conservada = tipoFlorService.actualizar(flor.getId(), sinCampoPrecios);
        assertEquals(2, conservada.getPrecios().size());

        TipoFlorDTO duplicada = florDto("Rosa", "5000", List.of(
                precio(2, "4900"),
                precio(2, "4800")));
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> tipoFlorService.actualizar(flor.getId(), duplicada));
        assertTrue(ex.getMessage().contains("No se puede repetir la cantidad 2"));

        assertEquals(2, tipoFlorService.obtenerPorId(flor.getId()).getPrecios().size());
    }

    @Test
    void testValidacionesDeCreacionYEliminacionDePrecios() {
        long antes = tipoFlorRepository.count();
        assertThrows(ValidacionException.class,
                () -> tipoFlorService.crear(florDto("Invalida", "5000", List.of(precio(0, "1000")))));
        assertThrows(ValidacionException.class,
                () -> tipoFlorService.crear(florDto("Invalida", "5000", List.of(precio(1, "0")))));
        assertEquals(antes, tipoFlorRepository.count());

        TipoFlorDTO flor = tipoFlorService.crear(florDto("Eliminable", "5000", List.of(precio(1, "5000"))));
        assertFalse(tipoFlorPrecioRepository.findByTipoFlorIdOrderByCantidadAsc(flor.getId()).isEmpty());
        tipoFlorService.eliminar(flor.getId());
        assertFalse(tipoFlorRepository.existsById(flor.getId()));
        assertTrue(tipoFlorPrecioRepository.findByTipoFlorIdOrderByCantidadAsc(flor.getId()).isEmpty());
    }
}
