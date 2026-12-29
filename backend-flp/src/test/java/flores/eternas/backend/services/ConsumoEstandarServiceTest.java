package flores.eternas.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.ConsumoEstandarDTO;
import flores.eternas.backend.dto.InventarioDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.DetalleRamo;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.TipoFlor;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.repository.TipoFlorRepository;

/**
 * Pruebas de recetas de consumo por flor, ramo, base personalizada y adición.
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class ConsumoEstandarServiceTest {

    @Autowired
    private ConsumoEstandarService consumoService;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private InventarioRepository inventarioRepository;

    @Autowired
    private TipoFlorRepository tipoFlorRepository;

    @Autowired
    private RamoRepository ramoRepository;

    private String sufijo;

    @BeforeEach
    void setUp() {
        sufijo = "-" + System.nanoTime();
    }

    private Inventario crearInsumo(String nombre, UnidadMedida unidad, String stock, Estado estado) {
        Inventario insumo = new Inventario();
        insumo.setNombreInventario(nombre + sufijo);
        insumo.setDescripcionInventario("Insumo de prueba");
        insumo.setUnidadMedida(unidad);
        insumo.setStock(stock != null ? new BigDecimal(stock) : null);
        insumo.setPrecioCosto(new BigDecimal("1000"));
        insumo.setPrecioVenta(new BigDecimal("2000"));
        insumo.setEstado(estado);
        return inventarioRepository.save(insumo);
    }

    private Inventario crearInsumo(String nombre, UnidadMedida unidad, String stock) {
        return crearInsumo(nombre, unidad, stock, Estado.DISPONIBLE);
    }

    private TipoFlor crearFlor(String nombre) {
        TipoFlor flor = new TipoFlor();
        flor.setDescripcionFlor(nombre + sufijo);
        flor.setPrecioUnidad(new BigDecimal("3000"));
        flor.setPorcentajePorMayor(new BigDecimal("0.10"));
        return tipoFlorRepository.save(flor);
    }

    private Ramo crearRamo(String nombre, TipoFlor flor, int cantidadFlores) {
        Ramo ramo = new Ramo();
        ramo.setNombreRamo(nombre + sufijo);
        ramo.setPrecioRamo(new BigDecimal("50000"));
        ramo.setDisponible(true);
        ramo.setStock(10);
        ramo = ramoRepository.save(ramo);

        if (flor != null) {
            DetalleRamo detalle = new DetalleRamo();
            detalle.setTipoFlor(flor);
            detalle.setCantidad(cantidadFlores);
            detalle.setRamo(ramo);
            List<DetalleRamo> detalles = new ArrayList<>();
            detalles.add(detalle);
            ramo.setDetallesRamo(detalles);
            ramo = ramoRepository.save(ramo);
        }
        return ramo;
    }

    private ConsumoEstandarDTO.ReglaRequest regla(Inventario insumo, String cantidad) {
        return new ConsumoEstandarDTO.ReglaRequest(insumo.getId(), new BigDecimal(cantidad), null);
    }

    private void assertCantidad(Map<Long, BigDecimal> resultado, Long insumoId, String esperado) {
        assertTrue(resultado.containsKey(insumoId), "Se esperaba consumo del insumo " + insumoId);
        assertEquals(0, new BigDecimal(esperado).compareTo(resultado.get(insumoId)),
                "Cantidad esperada " + esperado + " pero fue " + resultado.get(insumoId));
    }

    @Test
    void testConsumoRamoCombinaRecetaFijaYFlores() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20");
        Inventario papel = crearInsumo("Papel", UnidadMedida.HOJA, "0.5");
        TipoFlor rosa = crearFlor("Rosa");
        Ramo ramo = crearRamo("Ramo Premium", rosa, 10);

        consumoService.reemplazar("FLOR", rosa.getId(), List.of(
                regla(cinta, "0.25"),
                regla(papel, "0.10")));
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(
                regla(cinta, "1.5"),
                regla(papel, "2")));

        Map<Long, BigDecimal> unRamo = consumoService.calcularConsumoRamo(ramo.getId(), 1);
        assertCantidad(unRamo, cinta.getId(), "4.0");
        assertCantidad(unRamo, papel.getId(), "3.0");

        Map<Long, BigDecimal> dosRamos = consumoService.calcularConsumoRamo(ramo.getId(), 2);
        assertCantidad(dosRamos, cinta.getId(), "8.0");
        assertCantidad(dosRamos, papel.getId(), "6.0");
    }

    @Test
    void testConsumoPersonalizadoBaseFloresYAdiciones() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "30");
        Inventario papel = crearInsumo("Papel", UnidadMedida.HOJA, "10");
        Inventario mono = crearInsumo("Moño", UnidadMedida.UNIDAD, "5");
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "10");
        TipoFlor rosa = crearFlor("Rosa");

        consumoService.reemplazar("BASE_PERSONALIZADO", null, List.of(
                regla(cinta, "1.0"),
                regla(papel, "1")));
        consumoService.reemplazar("FLOR", rosa.getId(), List.of(regla(cinta, "0.2")));
        consumoService.reemplazar("ADICION", mono.getId(), List.of(regla(cinta, "0.5")));

        Map<Long, Integer> flores = new HashMap<>();
        flores.put(rosa.getId(), 10);
        Map<Long, Integer> adiciones = new HashMap<>();
        adiciones.put(mono.getId(), 2);
        adiciones.put(tarjeta.getId(), 2);

        Map<Long, BigDecimal> resultado = consumoService.calcularConsumoPersonalizado(flores, adiciones, 1);

        assertCantidad(resultado, cinta.getId(), "4.0");
        assertCantidad(resultado, papel.getId(), "1");
        assertCantidad(resultado, tarjeta.getId(), "2");
        assertFalse(resultado.containsKey(mono.getId()), "La adición con receta no debe consumir su propio stock");
    }

    @Test
    void testAdicionConRecetaNoConsumeSuPropioStock() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20");
        Inventario mono = crearInsumo("Moño", UnidadMedida.UNIDAD, "5");
        consumoService.reemplazar("ADICION", mono.getId(), List.of(regla(cinta, "0.5")));

        Map<Long, BigDecimal> resultado = consumoService.calcularConsumoAdicion(mono.getId(), 2);

        assertEquals(1, resultado.size());
        assertCantidad(resultado, cinta.getId(), "1.0");
    }

    @Test
    void testAdicionSinRecetaConsumeStockPropioUnoAUno() {
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "10");

        Map<Long, BigDecimal> resultado = consumoService.calcularConsumoAdicion(tarjeta.getId(), 3);

        assertEquals(1, resultado.size());
        assertCantidad(resultado, tarjeta.getId(), "3");
        assertFalse(consumoService.tieneRecetaAdicion(tarjeta.getId()));
    }

    @Test
    void testStockIlimitadoSeIncluyeEnElCalculo() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, null);
        TipoFlor rosa = crearFlor("Rosa");
        consumoService.reemplazar("FLOR", rosa.getId(), List.of(regla(cinta, "0.25")));

        Map<Long, BigDecimal> resultado = consumoService.calcularConsumoRamo(
                crearRamo("Ramo ilimitado", rosa, 4).getId(), 1);

        assertCantidad(resultado, cinta.getId(), "1.0");
    }

    @Test
    void testRamoSinReglasNoConsumeInsumos() {
        TipoFlor rosa = crearFlor("Rosa");
        Ramo ramo = crearRamo("Ramo sin receta", rosa, 5);

        Map<Long, BigDecimal> resultado = consumoService.calcularConsumoRamo(ramo.getId(), 1);

        assertTrue(resultado.isEmpty());
    }

    @Test
    void testReemplazarYListarReglas() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20");
        Inventario papel = crearInsumo("Papel", UnidadMedida.HOJA, "5");
        TipoFlor rosa = crearFlor("Rosa");

        List<ConsumoEstandarDTO> guardadas = consumoService.reemplazar("FLOR", rosa.getId(), List.of(
                regla(cinta, "0.25"),
                regla(papel, "2")));
        assertEquals(2, guardadas.size());

        List<ConsumoEstandarDTO> listadas = consumoService.listar("FLOR", rosa.getId());
        assertEquals(2, listadas.size());
        assertEquals(UnidadMedida.METRO, listadas.stream()
                .filter(r -> r.getInventarioInsumoId().equals(cinta.getId()))
                .findFirst().orElseThrow().getUnidadMedida());
        assertNotNull(listadas.get(0).getNombreInsumo());
        assertEquals(rosa.getId(), listadas.get(0).getTipoFlorId());

        List<ConsumoEstandarDTO> reemplazadas = consumoService.reemplazar("FLOR", rosa.getId(), List.of(
                regla(cinta, "0.5")));
        assertEquals(1, reemplazadas.size());

        List<ConsumoEstandarDTO> finales = consumoService.listar("FLOR", rosa.getId());
        assertEquals(1, finales.size());
        assertEquals(0, new BigDecimal("0.5").compareTo(finales.get(0).getCantidad()));
    }

    @Test
    void testValidacionesDeAmbitosYReglas() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20");
        Inventario mono = crearInsumo("Moño", UnidadMedida.UNIDAD, "5");
        Inventario agotado = crearInsumo("Agotado", UnidadMedida.METRO, "5", Estado.SE_ACABARON);
        TipoFlor rosa = crearFlor("Rosa");

        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("FLOR", null, List.of(regla(cinta, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("INVALIDO", rosa.getId(), List.of(regla(cinta, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("FLOR", rosa.getId(), List.of(regla(cinta, "0"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("FLOR", rosa.getId(), List.of(regla(mono, "0.5"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("FLOR", rosa.getId(), List.of(
                        regla(cinta, "1"), regla(cinta, "2"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("ADICION", mono.getId(), List.of(regla(mono, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("FLOR", rosa.getId(), List.of(regla(agotado, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("FLOR", rosa.getId(), List.of(
                        new ConsumoEstandarDTO.ReglaRequest(cinta.getId(), new BigDecimal("0.1234"), null))));
    }

    @Test
    void testTieneRecetasActivasConsideraInsumoYAdicion() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20");
        Inventario mono = crearInsumo("Moño", UnidadMedida.UNIDAD, "5");
        TipoFlor rosa = crearFlor("Rosa");

        assertFalse(consumoService.tieneRecetasActivas(cinta.getId()));
        consumoService.reemplazar("FLOR", rosa.getId(), List.of(regla(cinta, "0.25")));
        assertTrue(consumoService.tieneRecetasActivas(cinta.getId()));

        consumoService.reemplazar("ADICION", mono.getId(), List.of(regla(cinta, "0.5")));
        assertTrue(consumoService.tieneRecetasActivas(mono.getId()));
        assertTrue(consumoService.tieneRecetaAdicion(mono.getId()));
    }

    @Test
    void testNoPermiteCambiarUnidadConRecetasActivas() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20");
        TipoFlor rosa = crearFlor("Rosa");
        consumoService.reemplazar("FLOR", rosa.getId(), List.of(regla(cinta, "0.25")));

        InventarioDTO cambio = new InventarioDTO();
        cambio.setNombre(cinta.getNombreInventario());
        cambio.setDescripcion(cinta.getDescripcionInventario());
        cambio.setPrecioCosto(cinta.getPrecioCosto());
        cambio.setPrecioVenta(cinta.getPrecioVenta());
        cambio.setStock(cinta.getStock());
        cambio.setUnidadMedida(UnidadMedida.CENTIMETRO);

        assertThrows(ValidacionException.class,
                () -> inventarioService.actualizar(cinta.getId(), cambio));

        cambio.setUnidadMedida(UnidadMedida.METRO);
        InventarioDTO actualizado = inventarioService.actualizar(cinta.getId(), cambio);
        assertEquals(UnidadMedida.METRO, actualizado.getUnidadMedida());
    }
}
