package flores.eternas.backend.controller;

import flores.eternas.backend.dto.*;
import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.services.PedidoService;
import flores.eternas.backend.services.RamoService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {

    private final RamoService ramoService;
    private final PedidoService pedidoService;

    public CatalogoController(RamoService ramoService, PedidoService pedidoService) {
        this.ramoService = ramoService;
        this.pedidoService = pedidoService;
    }

    @GetMapping
    public ResponseEntity<CatalogoResponse> obtenerCatalogo() {
        CatalogoResponse catalogo = ramoService.obtenerCatalogo();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(catalogo);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerDetalle(@PathVariable Long id) {
        RamoDetalleDTO detalle = ramoService.obtenerDetalle(id);
        if (detalle == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(detalle);
    }

    @GetMapping("/predefinidos")
    public ResponseEntity<List<RamoResumenDTO>> listarPredefinidos() {
        List<RamoResumenDTO> ramos = ramoService.listarPredefinidos();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ramos);
    }

    @GetMapping("/temporada")
    public ResponseEntity<List<RamoResumenDTO>> listarTemporada() {
        List<RamoResumenDTO> ramos = ramoService.listarTemporada();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ramos);
    }

    @GetMapping("/flores-disponibles")
    public ResponseEntity<List<FlorDisponibleDTO>> listarFloresDisponibles() {
        List<FlorDisponibleDTO> flores = ramoService.listarFloresDisponibles();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(flores);
    }

    /**
     * Revalida disponibilidad de ramos e insumos para un carrito sin crear pedido
     * ni reservas. Expuesto públicamente para el flujo de compra.
     *
     * @param request datos del carrito
     * @return disponibilidad y lista de conflictos con recurso, cantidades y unidad
     * @author santiago
     */
    @PostMapping("/validar-stock")
    public ResponseEntity<ValidarStockResponseDTO> validarStock(@RequestBody(required = false) PedidoRequestDTO request) {
        List<StockInsuficienteException.DetalleStockInsuficiente> conflictos =
                pedidoService.validarStockPedido(request);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new ValidarStockResponseDTO(conflictos.isEmpty(), conflictos));
    }

    @PostMapping("/seed")
    public ResponseEntity<String> seedCatalogo() {
        ramoService.seedCatalogo();
        return ResponseEntity.ok("Catálogo poblado con 10 ramos por sección");
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "OK"));
    }
}
