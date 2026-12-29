package flores.eternas.backend;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.InventarioDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.services.InventarioService;
import jakarta.persistence.EntityNotFoundException;

/**
 * Pruebas de integracion del inventario: unidades de medida, stock decimal,
 * precio de venta y estado por defecto.
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class InventarioIntegrationTest {

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private InventarioRepository inventarioRepository;

    private InventarioDTO dto(String nombre, String stock, String precioCosto) {
        InventarioDTO dto = new InventarioDTO();
        dto.setNombre(nombre);
        dto.setDescripcion("Producto de prueba");
        dto.setPrecioCosto(precioCosto != null ? new BigDecimal(precioCosto) : null);
        dto.setStock(stock != null ? new BigDecimal(stock) : null);
        return dto;
    }

    @Test
    void testCrearInventarioConValoresPorDefecto() {
        InventarioDTO creado = inventarioService.crear(dto("Corona Test", "20", "15000"));

        assertNotNull(creado.getId());
        assertEquals("Corona Test", creado.getNombre());
        assertEquals(0, new BigDecimal("20").compareTo(creado.getStock()));
        assertEquals(UnidadMedida.UNIDAD, creado.getUnidadMedida());
        assertEquals(TipoInsumo.INSUMO, creado.getTipo());
        assertNull(creado.getPrecioVenta());
        assertEquals(0, BigDecimal.ZERO.compareTo(creado.getStockReservado()));
        assertEquals(0, new BigDecimal("20").compareTo(creado.getStockVendible()));
        assertTrue(creado.isDisponibleEfectivo());

        Inventario guardado = inventarioRepository.findById(creado.getId()).orElseThrow();
        assertEquals(Estado.DISPONIBLE, guardado.getEstado());
        assertEquals(UnidadMedida.UNIDAD, guardado.getUnidadMedida());
    }

    @Test
    void testCrearInventarioConUnidadMetricaYStockDecimal() {
        InventarioDTO dto = dto("Cinta saten", "12.5", "2000");
        dto.setUnidadMedida(UnidadMedida.METRO);
        dto.setTipo(TipoInsumo.ADICION);
        dto.setPrecioVenta(new BigDecimal("3500"));

        InventarioDTO creado = inventarioService.crear(dto);

        assertEquals(UnidadMedida.METRO, creado.getUnidadMedida());
        assertEquals(0, new BigDecimal("12.5").compareTo(creado.getStock()));
        assertEquals("3500", creado.getPrecioVenta().toPlainString());
    }

    @Test
    void testCrearHojaAdmiteFracciones() {
        InventarioDTO dto = dto("Papel coreano", "0.25", "500");
        dto.setUnidadMedida(UnidadMedida.HOJA);

        InventarioDTO creado = inventarioService.crear(dto);

        assertEquals(0, new BigDecimal("0.25").compareTo(creado.getStock()));
    }

    @Test
    void testCrearPliegoAdmiteFracciones() {
        InventarioDTO dto = dto("Fomi", "0.05", "2000");
        dto.setUnidadMedida(UnidadMedida.PLIEGO);

        InventarioDTO creado = inventarioService.crear(dto);

        assertEquals(UnidadMedida.PLIEGO, creado.getUnidadMedida());
        assertEquals(0, new BigDecimal("0.05").compareTo(creado.getStock()));
    }

    @Test
    void testCrearUnidadDiscretaRechazaFracciones() {
        InventarioDTO dto = dto("Moño", "1.5", "3000");
        dto.setUnidadMedida(UnidadMedida.UNIDAD);

        assertThrows(ValidacionException.class, () -> inventarioService.crear(dto));
    }

    @Test
    void testCrearRechazaMasDeTresDecimales() {
        InventarioDTO dto = dto("Cinta", "1.2345", "2000");
        dto.setUnidadMedida(UnidadMedida.METRO);

        assertThrows(ValidacionException.class, () -> inventarioService.crear(dto));
    }

    @Test
    void testCrearRechazaStockNegativo() {
        assertThrows(ValidacionException.class, () -> inventarioService.crear(dto("Stock negativo", "-1", "1000")));
    }

    @Test
    void testCrearRechazaPrecioVentaNegativo() {
        InventarioDTO dto = dto("Precio negativo", "5", "1000");
        dto.setTipo(TipoInsumo.ADICION);
        dto.setPrecioVenta(new BigDecimal("-10"));

        assertThrows(ValidacionException.class, () -> inventarioService.crear(dto));
    }

    @Test
    void testCrearConStockIlimitadoEsDisponible() {
        InventarioDTO dto = dto("Stock ilimitado", null, "1000");
        dto.setUnidadMedida(UnidadMedida.METRO);

        InventarioDTO creado = inventarioService.crear(dto);

        assertNull(creado.getStock());
        assertNull(creado.getStockVendible());
        assertTrue(creado.isDisponibleEfectivo());
    }

    @Test
    void testCrearConStockCeroNoEstaDisponible() {
        InventarioDTO creado = inventarioService.crear(dto("Sin stock", "0", "1000"));

        assertFalse(creado.isDisponibleEfectivo());
        assertEquals(0, BigDecimal.ZERO.compareTo(creado.getStockVendible()));
    }

    @Test
    void testActualizarInventario() {
        InventarioDTO creado = inventarioService.crear(dto("Producto Original", "5", "10000"));

        InventarioDTO actualizado = new InventarioDTO();
        actualizado.setNombre("Producto Actualizado");
        actualizado.setDescripcion("Descripcion Actualizada");
        actualizado.setPrecioCosto(new BigDecimal("20000"));
        actualizado.setTipo(TipoInsumo.ADICION);
        actualizado.setPrecioVenta(new BigDecimal("25000"));
        actualizado.setStock(new BigDecimal("10.5"));
        actualizado.setUnidadMedida(UnidadMedida.METRO);

        InventarioDTO resultado = inventarioService.actualizar(creado.getId(), actualizado);

        assertEquals("Producto Actualizado", resultado.getNombre());
        assertEquals(0, new BigDecimal("10.5").compareTo(resultado.getStock()));
        assertEquals(UnidadMedida.METRO, resultado.getUnidadMedida());
        assertEquals("25000", resultado.getPrecioVenta().toPlainString());
        assertEquals(Estado.DISPONIBLE, resultado.getEstado());
    }

    @Test
    void testActualizarSinPrecioVentaUsaPrecioCostoParaAdicion() {
        InventarioDTO inicial = dto("Producto", "5", "10000");
        inicial.setTipo(TipoInsumo.ADICION);
        InventarioDTO creado = inventarioService.crear(inicial);
        InventarioDTO actualizado = dto("Producto", "6", "12000");
        actualizado.setTipo(TipoInsumo.ADICION);

        InventarioDTO resultado = inventarioService.actualizar(creado.getId(), actualizado);

        assertEquals("12000", resultado.getPrecioVenta().toPlainString());
    }

    @Test
    void testInsumoNoGuardaPrecioVenta() {
        InventarioDTO inicial = dto("Cinta azul", "5", "10000");
        inicial.setTipo(TipoInsumo.INSUMO);
        inicial.setPrecioVenta(new BigDecimal("15000"));

        InventarioDTO creado = inventarioService.crear(inicial);

        assertEquals(TipoInsumo.INSUMO, creado.getTipo());
        assertNull(creado.getPrecioVenta());
    }

    @Test
    void testObtenerInventarioInexistente() {
        assertThrows(
                EntityNotFoundException.class,
                () -> inventarioService.obtenerPorId(999999L)
        );
    }

    @Test
    void testEliminarInventarioInexistente() {
        assertThrows(
                EntityNotFoundException.class,
                () -> inventarioService.eliminar(999999L)
        );
    }
}
