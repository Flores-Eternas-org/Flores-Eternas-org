package flores.eternas.backend.controller;

import flores.eternas.backend.dto.ConsumoEstandarDTO;
import flores.eternas.backend.services.ConsumoEstandarService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API administrativa para configurar recetas de consumo de insumos.
 * @author santiago
 */
@RestController
@RequestMapping("/api/admin/consumos")
@PreAuthorize("hasRole('ADMIN')")
public class ConsumoEstandarController {

    private final ConsumoEstandarService consumoService;

    public ConsumoEstandarController(ConsumoEstandarService consumoService) {
        this.consumoService = consumoService;
    }

    @GetMapping
    public ResponseEntity<List<ConsumoEstandarDTO>> listar(
            @RequestParam(required = false) String ambito,
            @RequestParam(required = false) Long referenciaId) {
        return ResponseEntity.ok(consumoService.listar(ambito, referenciaId));
    }

    @PutMapping
    public ResponseEntity<List<ConsumoEstandarDTO>> reemplazar(
            @RequestBody ConsumoEstandarDTO.ReemplazoRequest request) {
        return ResponseEntity.ok(consumoService.reemplazar(
                request.getAmbito(),
                request.getReferenciaId(),
                request.getReglas()
        ));
    }

    @PutMapping("/{ambito}/{referenciaId}")
    public ResponseEntity<List<ConsumoEstandarDTO>> reemplazarPorRuta(
            @PathVariable String ambito,
            @PathVariable Long referenciaId,
            @RequestBody List<ConsumoEstandarDTO.ReglaRequest> reglas) {
        return ResponseEntity.ok(consumoService.reemplazar(ambito, referenciaId, reglas));
    }

    @PutMapping("/{ambito}")
    public ResponseEntity<List<ConsumoEstandarDTO>> reemplazarSinReferencia(
            @PathVariable String ambito,
            @RequestBody List<ConsumoEstandarDTO.ReglaRequest> reglas) {
        return ResponseEntity.ok(consumoService.reemplazar(ambito, null, reglas));
    }
}
