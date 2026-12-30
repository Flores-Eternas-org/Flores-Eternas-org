package flores.eternas.backend.services;

import flores.eternas.backend.dto.RamoInsumoDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.ConsumoEstandar;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.ConsumoEstandarRepository;
import flores.eternas.backend.repository.InventarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gestiona los insumos configurados por ramo de catalogo y el descuento de
 * inventario cuando el ramo se publica o actualiza.
 *
 * @author santiago
 */
@Service
public class ConsumoEstandarService {

    private static final int MAX_DECIMALES = 3;

    private final ConsumoEstandarRepository consumoRepository;
    private final InventarioRepository inventarioRepository;

    public ConsumoEstandarService(ConsumoEstandarRepository consumoRepository,
                                  InventarioRepository inventarioRepository) {
        this.consumoRepository = consumoRepository;
        this.inventarioRepository = inventarioRepository;
    }

    @Transactional(readOnly = true)
    public List<RamoInsumoDTO> listarPorRamo(Long ramoId) {
        if (ramoId == null) return List.of();
        return consumoRepository.findByRamoId(ramoId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConsumoEstandar> obtenerEntidadesPorRamo(Long ramoId) {
        if (ramoId == null) return List.of();
        return new ArrayList<>(consumoRepository.findByRamoId(ramoId));
    }

    /**
     * Nombres de los ramos que usan un insumo como parte de su configuracion.
     * Se usa para impedir cambios de unidad que alterarian esas cantidades.
     */
    @Transactional(readOnly = true)
    public List<String> ramosQueUsanInsumo(Long insumoId) {
        if (insumoId == null) return List.of();
        return consumoRepository.findActivosPorInsumo(insumoId).stream()
                .map(ConsumoEstandar::getRamo)
                .filter(r -> r != null && r.getNombreRamo() != null)
                .map(Ramo::getNombreRamo)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Reemplaza los insumos del ramo y ajusta el stock del inventario segun
     * la asignacion anterior y la nueva.
     *
     * Reglas:
     * - Publicado con stock N: descuenta cantidad * N.
     * - Venta de ramos: no toca estos insumos (solo ReservaStockService toca stock del ramo).
     * - Cambio de stock/insumos/publicacion: restaura lo anterior y aplica lo nuevo.
     */
    @Transactional
    public void aplicarInsumos(Ramo ramo,
                               List<ConsumoEstandar> reglasAnteriores,
                               boolean estabaPublicado,
                               Integer stockAnterior,
                               List<RamoInsumoDTO> nuevasReglas,
                               boolean quedaPublicado,
                               Integer stockNuevo) {
        List<ConsumoEstandar> anteriores = reglasAnteriores != null ? reglasAnteriores : List.of();

        List<RamoInsumoDTO> reglasFinales;
        if (nuevasReglas == null) {
            reglasFinales = anteriores.stream().map(this::toDTO).toList();
        } else {
            reglasFinales = nuevasReglas;
        }

        List<ConsumoEstandar> nuevas = validarReglas(ramo, reglasFinales);

        Map<Long, BigDecimal> asignacionAnterior = calcularAsignacion(anteriores, estabaPublicado, stockAnterior);
        Map<Long, BigDecimal> asignacionNueva = calcularAsignacion(nuevas, quedaPublicado, stockNuevo);

        Set<Long> insumoIds = new HashSet<>();
        insumoIds.addAll(asignacionAnterior.keySet());
        insumoIds.addAll(asignacionNueva.keySet());

        for (Long insumoId : insumoIds) {
            BigDecimal anterior = asignacionAnterior.getOrDefault(insumoId, BigDecimal.ZERO);
            BigDecimal nueva = asignacionNueva.getOrDefault(insumoId, BigDecimal.ZERO);
            BigDecimal delta = nueva.subtract(anterior);
            if (delta.signum() == 0) continue;

            Inventario inventario = inventarioRepository.findByIdForUpdate(insumoId)
                    .orElseThrow(() -> new ValidacionException("Insumo no encontrado: " + insumoId));
            if (inventario.getStock() == null) {
                continue;
            }

            BigDecimal stockActual = inventario.getStock();
            BigDecimal stockResultante = stockActual.subtract(delta);
            if (stockResultante.signum() < 0) {
                throw new ValidacionException("Stock insuficiente de " + inventario.getNombreInventario()
                        + " para publicar/actualizar el ramo " + ramo.getNombreRamo()
                        + ". Necesitas " + delta.stripTrailingZeros().toPlainString()
                        + " " + etiquetaUnidad(inventario.getUnidadMedida())
                        + " y hay " + stockActual.stripTrailingZeros().toPlainString() + ".");
            }
            inventario.setStock(stockResultante);
            inventarioRepository.save(inventario);
        }

        List<ConsumoEstandar> existentes = consumoRepository.findByRamoId(ramo.getId());
        if (!existentes.isEmpty()) {
            consumoRepository.deleteAll(existentes);
            consumoRepository.flush();
        }
        if (!nuevas.isEmpty()) {
            consumoRepository.saveAll(nuevas);
        }
    }

    private List<ConsumoEstandar> validarReglas(Ramo ramo, List<RamoInsumoDTO> reglas) {
        List<ConsumoEstandar> nuevas = new ArrayList<>();
        if (reglas == null) return nuevas;
        Set<Long> vistos = new HashSet<>();
        for (RamoInsumoDTO dto : reglas) {
            if (dto == null || dto.getInventarioInsumoId() == null) {
                throw new ValidacionException("Cada insumo del ramo debe ser valido");
            }
            if (!vistos.add(dto.getInventarioInsumoId())) {
                throw new ValidacionException("No se puede repetir el mismo insumo en un ramo");
            }
            BigDecimal cantidad = dto.getCantidad();
            if (cantidad == null || cantidad.signum() <= 0) {
                throw new ValidacionException("La cantidad de cada insumo debe ser mayor a cero");
            }
            Inventario insumo = inventarioRepository.findById(dto.getInventarioInsumoId())
                    .orElseThrow(() -> new ValidacionException("Insumo no encontrado: " + dto.getInventarioInsumoId()));
            if (insumo.getTipo() != TipoInsumo.INSUMO) {
                throw new ValidacionException("Solo los insumos de tipo Insumo pueden usarse en un ramo");
            }
            validarCantidad(cantidad, insumo.getUnidadMedida());

            ConsumoEstandar regla = new ConsumoEstandar();
            regla.setRamo(ramo);
            regla.setInventarioInsumo(insumo);
            regla.setCantidad(cantidad);
            regla.setDescripcion(dto.getDescripcion());
            regla.setActivo(true);
            nuevas.add(regla);
        }
        return nuevas;
    }

    private Map<Long, BigDecimal> calcularAsignacion(List<ConsumoEstandar> reglas,
                                                     boolean publicado,
                                                     Integer stock) {
        Map<Long, BigDecimal> resultado = new HashMap<>();
        if (!publicado || stock == null || stock <= 0 || reglas == null) {
            return resultado;
        }
        BigDecimal factor = BigDecimal.valueOf(stock);
        for (ConsumoEstandar regla : reglas) {
            if (regla == null || regla.getInventarioInsumo() == null
                    || regla.getCantidad() == null || regla.getCantidad().signum() <= 0) {
                continue;
            }
            resultado.merge(regla.getInventarioInsumo().getId(),
                    regla.getCantidad().multiply(factor), BigDecimal::add);
        }
        return resultado;
    }

    private void validarCantidad(BigDecimal cantidad, UnidadMedida unidad) {
        int decimales = cantidad.stripTrailingZeros().scale();
        if (unidad != null && !unidad.permiteDecimales() && decimales > 0) {
            throw new ValidacionException("La unidad " + unidad + " solo admite cantidades enteras");
        }
        if (decimales > MAX_DECIMALES) {
            throw new ValidacionException("La cantidad admite como maximo " + MAX_DECIMALES + " decimales");
        }
    }

    private RamoInsumoDTO toDTO(ConsumoEstandar regla) {
        Inventario insumo = regla.getInventarioInsumo();
        return new RamoInsumoDTO(
                regla.getId(),
                insumo != null ? insumo.getId() : null,
                insumo != null ? insumo.getNombreInventario() : null,
                insumo != null ? insumo.getUnidadMedida() : null,
                regla.getCantidad(),
                regla.getDescripcion()
        );
    }

    private String etiquetaUnidad(UnidadMedida unidad) {
        if (unidad == null) return "unidades";
        return switch (unidad) {
            case UNIDAD -> "unidades";
            case PLIEGO -> "pliegos";
            case HOJA -> "hojas";
            case METRO -> "metros";
            case CENTIMETRO -> "centimetros";
            case GRAMO -> "gramos";
            case KILOGRAMO -> "kilogramos";
        };
    }
}
