package flores.eternas.backend.controller;

import flores.eternas.backend.dto.DescuentoDTO;
import flores.eternas.backend.dto.DomicilioGratisDTO;
import flores.eternas.backend.dto.PromocionesVigentesDTO;
import flores.eternas.backend.services.PromocionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PromocionController {

    private final PromocionService service;

    public PromocionController(PromocionService service) {
        this.service = service;
    }

    @GetMapping("/promociones/vigentes")
    public ResponseEntity<PromocionesVigentesDTO> vigentes() {
        return ResponseEntity.ok(service.vigentes());
    }

    @GetMapping("/admin/descuentos")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DescuentoDTO>> listarDescuentos() {
        return ResponseEntity.ok(service.listarDescuentos());
    }

    @PostMapping("/admin/descuentos")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DescuentoDTO> crearDescuento(@RequestBody DescuentoDTO dto) {
        return ResponseEntity.ok(service.crearDescuento(dto));
    }

    @PutMapping("/admin/descuentos/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DescuentoDTO> actualizarDescuento(@PathVariable Long id, @RequestBody DescuentoDTO dto) {
        return ResponseEntity.ok(service.actualizarDescuento(id, dto));
    }

    @DeleteMapping("/admin/descuentos/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminarDescuento(@PathVariable Long id) {
        service.eliminarDescuento(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/domicilios-gratis")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DomicilioGratisDTO>> listarDomiciliosGratis() {
        return ResponseEntity.ok(service.listarDomiciliosGratis());
    }

    @PostMapping("/admin/domicilios-gratis")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DomicilioGratisDTO> crearDomicilioGratis(@RequestBody DomicilioGratisDTO dto) {
        return ResponseEntity.ok(service.crearDomicilioGratis(dto));
    }

    @PutMapping("/admin/domicilios-gratis/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DomicilioGratisDTO> actualizarDomicilioGratis(@PathVariable Long id, @RequestBody DomicilioGratisDTO dto) {
        return ResponseEntity.ok(service.actualizarDomicilioGratis(id, dto));
    }

    @DeleteMapping("/admin/domicilios-gratis/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminarDomicilioGratis(@PathVariable Long id) {
        service.eliminarDomicilioGratis(id);
        return ResponseEntity.noContent().build();
    }
}
