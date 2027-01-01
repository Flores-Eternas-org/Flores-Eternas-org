package flores.eternas.backend.controller;

import flores.eternas.backend.dto.ZonaEnvioDTO;
import flores.eternas.backend.services.ZonaEnvioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ZonaEnvioController {

    private final ZonaEnvioService service;

    public ZonaEnvioController(ZonaEnvioService service) {
        this.service = service;
    }

    @GetMapping("/zonas-envio")
    public ResponseEntity<List<ZonaEnvioDTO>> listarActivas(@RequestParam(required = false) String ciudad) {
        return ResponseEntity.ok(service.listarActivas(ciudad));
    }

    @GetMapping("/admin/zonas-envio")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ZonaEnvioDTO>> listarTodas() {
        return ResponseEntity.ok(service.listarTodas());
    }

    @PostMapping("/admin/zonas-envio")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ZonaEnvioDTO> crear(@RequestBody ZonaEnvioDTO dto) {
        return ResponseEntity.ok(service.crear(dto));
    }

    @PutMapping("/admin/zonas-envio/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ZonaEnvioDTO> actualizar(@PathVariable Long id, @RequestBody ZonaEnvioDTO dto) {
        return ResponseEntity.ok(service.actualizar(id, dto));
    }

    @DeleteMapping("/admin/zonas-envio/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
