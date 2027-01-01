package flores.eternas.backend.controller;

import flores.eternas.backend.dto.ClienteDetalleDTO;
import flores.eternas.backend.dto.ClienteResumenDTO;
import flores.eternas.backend.services.ClienteAdminService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/clientes")
public class ClienteAdminController {

    private final ClienteAdminService service;

    public ClienteAdminController(ClienteAdminService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ClienteResumenDTO>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(service.listarClientes(desde, hasta, q));
    }

    @GetMapping("/{email}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClienteDetalleDTO> detalle(@PathVariable String email) {
        return ResponseEntity.ok(service.obtenerCliente(email));
    }
}
