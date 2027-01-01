package flores.eternas.backend.controller;

import flores.eternas.backend.dto.EntradaStockRequest;
import flores.eternas.backend.dto.InventarioDTO;
import flores.eternas.backend.services.InventarioService;
import flores.eternas.backend.services.MovimientoStockService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventario")
public class InventarioController {

    private final InventarioService service;
    private final MovimientoStockService movimientoStockService;

    public InventarioController(InventarioService service, MovimientoStockService movimientoStockService) {
        this.service = service;
        this.movimientoStockService = movimientoStockService;
    }

    @GetMapping
    public ResponseEntity<List<InventarioDTO>> listarTodos() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventarioDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.obtenerPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventarioDTO> crear(@RequestBody InventarioDTO dto) {
    return ResponseEntity.ok(service.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventarioDTO> actualizar(@PathVariable Long id, @RequestBody InventarioDTO dto) {

        return ResponseEntity.ok(
            service.actualizar(id, dto)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/entrada")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InventarioDTO> registrarEntrada(@PathVariable Long id,
                                                          @Valid @RequestBody EntradaStockRequest request) {
        movimientoStockService.registrarEntrada(id, request);
        return ResponseEntity.ok(service.obtenerPorId(id));
    }

}