package flores.eternas.backend.services;

import flores.eternas.backend.dto.InventarioDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.repository.InventarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Gestiona los insumos del inventario, sus unidades de medida y su stock.
 * @author santiago
 */
@Service
@Transactional
public class InventarioService {

    private static final int MAX_DECIMALES = 3;

    private final InventarioRepository repository;
    private final ConsumoEstandarService consumoEstandarService;
    private final ReservaInsumoService reservaInsumoService;

    public InventarioService(InventarioRepository repository,
                             ConsumoEstandarService consumoEstandarService,
                             ReservaInsumoService reservaInsumoService) {
        this.repository = repository;
        this.consumoEstandarService = consumoEstandarService;
        this.reservaInsumoService = reservaInsumoService;
    }

    @Transactional(readOnly = true)
    public List<InventarioDTO> listarTodos() {
        return repository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public InventarioDTO obtenerPorId(Long id) {
        Inventario inventario = repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Inventario no encontrado"));

        return toDTO(inventario);
    }

    public InventarioDTO crear(InventarioDTO dto) {
        UnidadMedida unidad = dto.getUnidadMedida() != null ? dto.getUnidadMedida() : UnidadMedida.UNIDAD;
        TipoInsumo tipo = dto.getTipo() != null ? dto.getTipo() : TipoInsumo.INSUMO;
        validarDTO(dto, unidad, tipo);

        Inventario entity = new Inventario();
        entity.setNombreInventario(dto.getNombre());
        entity.setDescripcionInventario(dto.getDescripcion());
        entity.setPrecioCosto(normalizarPrecio(dto.getPrecioCosto()));
        entity.setPrecioVenta(tipo == TipoInsumo.ADICION
                ? normalizarPrecio(dto.getPrecioVenta() != null ? dto.getPrecioVenta() : dto.getPrecioCosto())
                : null);
        entity.setStock(dto.getStock());
        entity.setUnidadMedida(unidad);
        entity.setTipo(tipo);
        entity.setEstado(dto.getEstado() != null ? dto.getEstado() : Estado.DISPONIBLE);

        Inventario guardado = repository.save(entity);
        return toDTO(guardado);
    }

    public InventarioDTO actualizar(Long id, InventarioDTO dto) {
        Inventario entity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Inventario no encontrado con id: " + id));

        UnidadMedida unidadActual = entity.getUnidadMedida() != null ? entity.getUnidadMedida() : UnidadMedida.UNIDAD;
        UnidadMedida unidad = dto.getUnidadMedida() != null ? dto.getUnidadMedida() : unidadActual;
        TipoInsumo tipo = dto.getTipo() != null ? dto.getTipo() : (entity.getTipo() != null ? entity.getTipo() : TipoInsumo.INSUMO);
        validarDTO(dto, unidad, tipo);

        List<String> ramosQueUsan = consumoEstandarService.ramosQueUsanInsumo(id);
        if (unidad != unidadActual && !ramosQueUsan.isEmpty()) {
            throw new ValidacionException(
                    "No se puede cambiar la unidad de medida porque este insumo se usa en los ramos: "
                            + String.join(", ", ramosQueUsan)
                            + ". Quitalo de esos ramos primero.");
        }

        BigDecimal reservado = stockReservado(entity);
        if (dto.getStock() != null && dto.getStock().compareTo(reservado) < 0) {
            throw new ValidacionException(
                    "El stock no puede ser menor al stock reservado (" + reservado.stripTrailingZeros().toPlainString() + ")");
        }

        entity.setNombreInventario(dto.getNombre());
        entity.setDescripcionInventario(dto.getDescripcion());
        entity.setPrecioCosto(normalizarPrecio(dto.getPrecioCosto()));
        entity.setPrecioVenta(tipo == TipoInsumo.ADICION
                ? normalizarPrecio(dto.getPrecioVenta() != null ? dto.getPrecioVenta() : dto.getPrecioCosto())
                : null);
        entity.setStock(dto.getStock());
        entity.setUnidadMedida(unidad);
        entity.setTipo(tipo);
        if (dto.getEstado() != null) {
            entity.setEstado(dto.getEstado());
        } else if (entity.getEstado() == null) {
            entity.setEstado(Estado.DISPONIBLE);
        }

        Inventario guardado = repository.save(entity);
        return toDTO(guardado);
    }

    public void eliminar(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("Inventario no encontrado con id: " + id);
        }
        repository.deleteById(id);
    }

    /**
     * Convierte un insumo a DTO incluyendo stock reservado, vendible y disponibilidad.
     * @author santiago
     */
    public InventarioDTO toDTO(Inventario inventario) {
        BigDecimal reservado = stockReservado(inventario);
        BigDecimal stock = inventario.getStock();
        BigDecimal vendible = stock == null ? null : stock.subtract(reservado).max(BigDecimal.ZERO);
        boolean disponible = inventario.getEstado() == Estado.DISPONIBLE
                && (stock == null || vendible.compareTo(BigDecimal.ZERO) > 0);

        return new InventarioDTO(
                inventario.getId(),
                inventario.getNombreInventario(),
                inventario.getDescripcionInventario(),
                inventario.getPrecioCosto(),
                inventario.getPrecioVenta(),
                stock,
                inventario.getUnidadMedida(),
                reservado,
                vendible,
                disponible,
                inventario.getEstado(),
                inventario.getTipo(),
                consumoEstandarService.ramosQueUsanInsumo(inventario.getId())
        );
    }

    /**
     * Indica si una adicion puede venderse: debe estar disponible y, si tiene receta,
     * todos sus insumos deben tener stock vendible suficiente para una unidad.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public boolean adicionDisponible(Inventario adicion) {
        if (adicion == null || adicion.getEstado() != Estado.DISPONIBLE || adicion.getTipo() != TipoInsumo.ADICION) {
            return false;
        }
        InventarioDTO dto = toDTO(adicion);
        return dto.getStockVendible() == null || dto.getStockVendible().compareTo(BigDecimal.ZERO) > 0;
    }

    private BigDecimal stockReservado(Inventario inventario) {
        if (inventario.getId() == null) {
            return BigDecimal.ZERO;
        }
        return reservaInsumoService.reservadoActivo(inventario.getId(), java.time.Instant.now());
    }

    private void validarDTO(InventarioDTO dto, UnidadMedida unidad, TipoInsumo tipo) {
        BigDecimal stock = dto.getStock();
        if (stock != null) {
            if (stock.signum() < 0) {
                throw new ValidacionException("El stock no puede ser negativo");
            }
            int decimales = stock.stripTrailingZeros().scale();
            if (!unidad.permiteDecimales() && decimales > 0) {
                throw new ValidacionException("La unidad " + unidad + " solo admite cantidades enteras");
            }
            if (decimales > MAX_DECIMALES) {
                throw new ValidacionException("El stock admite como mÃ¡ximo " + MAX_DECIMALES + " decimales");
            }
        }
        validarPrecio(dto.getPrecioCosto(), "costo");
        if (tipo == TipoInsumo.ADICION) {
            validarPrecio(dto.getPrecioVenta(), "venta");
        }
    }

    private void validarPrecio(BigDecimal precio, String tipo) {
        if (precio != null && precio.signum() < 0) {
            throw new ValidacionException("El precio de " + tipo + " no puede ser negativo");
        }
    }

    private BigDecimal normalizarPrecio(BigDecimal precio) {
        return precio != null ? precio.setScale(0, RoundingMode.HALF_UP) : null;
    }
}

