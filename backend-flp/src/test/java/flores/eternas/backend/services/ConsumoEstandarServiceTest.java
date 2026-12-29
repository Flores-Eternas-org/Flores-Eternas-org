package flores.eternas.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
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
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.RamoRepository;

/**
 * Pruebas de insumos usados por ramos de catalogo y consumo simple de adiciones.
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
    private RamoRepository ramoRepository;

    private String sufijo;

    @BeforeEach
    void setUp() {
        sufijo = "-" + System.nanoTime();
    }

    private Inventario crearInsumo(String nombre, UnidadMedida unidad, String stock, TipoInsumo tipo) {
        Inventario insumo = new Inventario();
        insumo.setNombreInventario(nombre + sufijo);
        insumo.setDescripcionInventario("Insumo de prueba");
        insumo.setUnidadMedida(unidad);
        insumo.setStock(stock != null ? new BigDecimal(stock) : null);
        insumo.setPrecioCosto(new BigDecimal("1000"));
        insumo.setPrecioVenta(new BigDecimal("2000"));
        insumo.setTipo(tipo);
        insumo.setEstado(Estado.DISPONIBLE);
        return inventarioRepository.save(insumo);
    }

    private Ramo crearRamo(String nombre) {
        Ramo ramo = new Ramo();
        ramo.setNombreRamo(nombre + sufijo);
        ramo.setPrecioRamo(new BigDecimal("50000"));
        ramo.setDisponible(true);
        ramo.setStock(10);
        return ramoRepository.save(ramo);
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
    void testConsumoRamoSumaInsumosUsadosPorCantidadDeRamos() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20", TipoInsumo.INSUMO);
        Inventario papel = crearInsumo("Papel", UnidadMedida.HOJA, "0.5", TipoInsumo.INSUMO);
        Ramo ramo = crearRamo("Ramo Premium");

        consumoService.reemplazar("RAMO", ramo.getId(), List.of(
                regla(cinta, "1.5"),
                regla(papel, "2")));

        Map<Long, BigDecimal> unRamo = consumoService.calcularConsumoRamo(ramo.getId(), 1);
        assertCantidad(unRamo, cinta.getId(), "1.5");
        assertCantidad(unRamo, papel.getId(), "2");

        Map<Long, BigDecimal> dosRamos = consumoService.calcularConsumoRamo(ramo.getId(), 2);
        assertCantidad(dosRamos, cinta.getId(), "3.0");
        assertCantidad(dosRamos, papel.getId(), "4");
    }

    @Test
    void testConsumoFraccionDePliegoParaGirasol() {
        Inventario fomi = crearInsumo("Fomi", UnidadMedida.PLIEGO, "3", TipoInsumo.INSUMO);
        Ramo ramo = crearRamo("Ramo Girasol");

        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(fomi, "0.05")));

        Map<Long, BigDecimal> unRamo = consumoService.calcularConsumoRamo(ramo.getId(), 1);
        assertCantidad(unRamo, fomi.getId(), "0.05");

        Map<Long, BigDecimal> veinteRamos = consumoService.calcularConsumoRamo(ramo.getId(), 20);
        assertCantidad(veinteRamos, fomi.getId(), "1");
    }

    @Test
    void testConsumoFraccionDeHoja() {
        Inventario papel = crearInsumo("Papel coreano", UnidadMedida.HOJA, "5", TipoInsumo.INSUMO);
        Ramo ramo = crearRamo("Ramo Papel");

        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(papel, "0.25")));

        Map<Long, BigDecimal> unRamo = consumoService.calcularConsumoRamo(ramo.getId(), 1);
        assertCantidad(unRamo, papel.getId(), "0.25");
    }

    @Test
    void testRamoSinInsumosNoConsumeNada() {
        Ramo ramo = crearRamo("Ramo sin insumos");
        assertTrue(consumoService.calcularConsumoRamo(ramo.getId(), 1).isEmpty());
    }

    @Test
    void testPersonalizadoSoloConsumeAdicionesElegidasUnoAUno() {
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "10", TipoInsumo.ADICION);
        Inventario mono = crearInsumo("Moño", UnidadMedida.UNIDAD, "5", TipoInsumo.ADICION);

        Map<Long, Integer> flores = new HashMap<>();
        flores.put(999L, 10);
        Map<Long, Integer> adiciones = new HashMap<>();
        adiciones.put(tarjeta.getId(), 2);
        adiciones.put(mono.getId(), 1);

        Map<Long, BigDecimal> resultado = consumoService.calcularConsumoPersonalizado(flores, adiciones, 1);
        assertEquals(2, resultado.size());
        assertCantidad(resultado, tarjeta.getId(), "2");
        assertCantidad(resultado, mono.getId(), "1");
    }

    @Test
    void testAdicionConsumeSuPropioStockUnoAUno() {
        Inventario tarjeta = crearInsumo("Tarjeta", UnidadMedida.UNIDAD, "10", TipoInsumo.ADICION);

        Map<Long, BigDecimal> resultado = consumoService.calcularConsumoAdicion(tarjeta.getId(), 3);
        assertEquals(1, resultado.size());
        assertCantidad(resultado, tarjeta.getId(), "3");
        assertFalse(consumoService.tieneRecetaAdicion(tarjeta.getId()));
    }

    @Test
    void testReemplazarYListarInsumosDeRamo() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20", TipoInsumo.INSUMO);
        Inventario papel = crearInsumo("Papel", UnidadMedida.HOJA, "5", TipoInsumo.INSUMO);
        Ramo ramo = crearRamo("Ramo Listar");

        List<ConsumoEstandarDTO> guardadas = consumoService.reemplazar("RAMO", ramo.getId(), List.of(
                regla(cinta, "0.25"),
                regla(papel, "2")));
        assertEquals(2, guardadas.size());

        List<ConsumoEstandarDTO> listadas = consumoService.listar("RAMO", ramo.getId());
        assertEquals(2, listadas.size());
        assertEquals(UnidadMedida.METRO, listadas.stream()
                .filter(r -> r.getInventarioInsumoId().equals(cinta.getId()))
                .findFirst().orElseThrow().getUnidadMedida());
        assertNotNull(listadas.get(0).getNombreInsumo());

        List<ConsumoEstandarDTO> reemplazadas = consumoService.reemplazar("RAMO", ramo.getId(), List.of(
                regla(cinta, "0.5")));
        assertEquals(1, reemplazadas.size());
        assertEquals(0, new BigDecimal("0.5").compareTo(
                consumoService.listar("RAMO", ramo.getId()).get(0).getCantidad()));
    }

    @Test
    void testSoloPermiteAmbitoRamoEInsumosTipoInsumo() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20", TipoInsumo.INSUMO);
        Inventario adicion = crearInsumo("Moño", UnidadMedida.UNIDAD, "5", TipoInsumo.ADICION);
        Ramo ramo = crearRamo("Ramo Validaciones");

        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("FLOR", ramo.getId(), List.of(regla(cinta, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("ADICION", adicion.getId(), List.of(regla(cinta, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("RAMO", null, List.of(regla(cinta, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(cinta, "0"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(adicion, "1"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("RAMO", ramo.getId(), List.of(
                        regla(cinta, "1"), regla(cinta, "2"))));
        assertThrows(ValidacionException.class,
                () -> consumoService.reemplazar("RAMO", ramo.getId(), List.of(
                        new ConsumoEstandarDTO.ReglaRequest(cinta.getId(), new BigDecimal("0.1234"), null))));
    }

    @Test
    void testTieneRecetasActivasSoloParaInsumosDeRamo() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20", TipoInsumo.INSUMO);
        Inventario adicion = crearInsumo("Moño", UnidadMedida.UNIDAD, "5", TipoInsumo.ADICION);
        Ramo ramo = crearRamo("Ramo Activas");

        assertFalse(consumoService.tieneRecetasActivas(cinta.getId()));
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(cinta, "0.25")));
        assertTrue(consumoService.tieneRecetasActivas(cinta.getId()));
        assertFalse(consumoService.tieneRecetasActivas(adicion.getId()));
    }

    @Test
    void testNoPermiteCambiarUnidadDeInsumoUsadoEnRamo() {
        Inventario cinta = crearInsumo("Cinta", UnidadMedida.METRO, "20", TipoInsumo.INSUMO);
        Ramo ramo = crearRamo("Ramo Unidad");
        consumoService.reemplazar("RAMO", ramo.getId(), List.of(regla(cinta, "0.25")));

        InventarioDTO cambio = new InventarioDTO();
        cambio.setNombre(cinta.getNombreInventario());
        cambio.setDescripcion(cinta.getDescripcionInventario());
        cambio.setPrecioCosto(cinta.getPrecioCosto());
        cambio.setPrecioVenta(cinta.getPrecioVenta());
        cambio.setStock(cinta.getStock());
        cambio.setTipo(TipoInsumo.INSUMO);
        cambio.setUnidadMedida(UnidadMedida.CENTIMETRO);

        assertThrows(ValidacionException.class,
                () -> inventarioService.actualizar(cinta.getId(), cambio));

        cambio.setUnidadMedida(UnidadMedida.METRO);
        InventarioDTO actualizado = inventarioService.actualizar(cinta.getId(), cambio);
        assertEquals(UnidadMedida.METRO, actualizado.getUnidadMedida());
    }
}
