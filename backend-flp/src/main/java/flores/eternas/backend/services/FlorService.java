package flores.eternas.backend.services;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import flores.eternas.backend.dto.ColorFlorDTO;
import flores.eternas.backend.dto.InventarioDTO;
import flores.eternas.backend.dto.TipoFlorDTO;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.repository.ColorFlorRepository;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.TipoFlorRepository;

@Service
public class FlorService {

    private final TipoFlorRepository tipoFlorRepository;
    private final ColorFlorRepository colorFlorRepository;
    private final InventarioRepository inventarioRepository;
    private final InventarioService inventarioService;
    private final ConsumoEstandarService consumoEstandarService;
    private final TipoFlorService tipoFlorService;

    public FlorService(
            TipoFlorRepository tipoFlorRepository,
            ColorFlorRepository colorFlorRepository,
            InventarioRepository inventarioRepository,
            InventarioService inventarioService,
            ConsumoEstandarService consumoEstandarService,
            TipoFlorService tipoFlorService) {
        this.tipoFlorRepository = tipoFlorRepository;
        this.colorFlorRepository = colorFlorRepository;
        this.inventarioRepository = inventarioRepository;
        this.inventarioService = inventarioService;
        this.consumoEstandarService = consumoEstandarService;
        this.tipoFlorService = tipoFlorService;
    }

    public List<TipoFlorDTO> obtenerTiposFlor() {
        return tipoFlorRepository.findAll().stream()
                .map(tipoFlorService::toDTO)
                .collect(Collectors.toList());
    }

    public List<ColorFlorDTO> obtenerColoresFlor() {
        return colorFlorRepository.findAll().stream()
                .map(color -> new ColorFlorDTO(color.getId(), color.getDescripcionColor()))
                .collect(Collectors.toList());
    }

    public List<InventarioDTO> obtenerAdicionesDisponibles() {
        return inventarioRepository.findByEstado(Estado.DISPONIBLE).stream()
                .map(item -> {
                    InventarioDTO dto = inventarioService.toDTO(item);
                    if (consumoEstandarService.tieneRecetaAdicion(item.getId())) {
                        dto.setDisponibleEfectivo(recetaDisponible(item.getId()));
                    }
                    return dto;
                })
                .collect(Collectors.toList());
    }

    private boolean recetaDisponible(Long adicionId) {
        Map<Long, BigDecimal> requeridos = consumoEstandarService.calcularConsumoAdicion(adicionId, 1);
        for (Map.Entry<Long, BigDecimal> req : requeridos.entrySet()) {
            Inventario insumo = inventarioRepository.findById(req.getKey()).orElse(null);
            if (insumo == null || insumo.getEstado() != Estado.DISPONIBLE) {
                return false;
            }
            InventarioDTO insumoDto = inventarioService.toDTO(insumo);
            if (insumoDto.getStockVendible() != null
                    && insumoDto.getStockVendible().compareTo(req.getValue()) < 0) {
                return false;
            }
        }
        return true;
    }
}
