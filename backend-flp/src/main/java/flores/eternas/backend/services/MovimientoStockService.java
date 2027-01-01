package flores.eternas.backend.services;

import flores.eternas.backend.dto.EntradaStockRequest;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.MovimientoStock;
import flores.eternas.backend.model.enums.TipoMovimientoStock;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.MovimientoStockRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@Transactional
public class MovimientoStockService {

    private final MovimientoStockRepository movimientoRepository;
    private final InventarioRepository inventarioRepository;

    public MovimientoStockService(MovimientoStockRepository movimientoRepository,
                                  InventarioRepository inventarioRepository) {
        this.movimientoRepository = movimientoRepository;
        this.inventarioRepository = inventarioRepository;
    }

    public void registrarConsumo(Inventario insumo, BigDecimal cantidad, BigDecimal costoUnitario, Long pedidoId, LocalDateTime fecha) {
        if (insumo == null || cantidad == null || cantidad.signum() <= 0) {
            return;
        }
        BigDecimal costo = costoUnitario != null ? costoUnitario
                : (insumo.getPrecioCosto() != null ? insumo.getPrecioCosto() : BigDecimal.ZERO);
        MovimientoStock mov = new MovimientoStock();
        mov.setInventario(insumo);
        mov.setTipo(TipoMovimientoStock.CONSUMO);
        mov.setCantidad(cantidad);
        mov.setCostoUnitario(costo);
        mov.setFecha(fecha != null ? fecha : LocalDateTime.now());
        mov.setMotivo("Consumo por pedido pagado");
        mov.setPedidoId(pedidoId);
        movimientoRepository.save(mov);
    }

    public void registrarEntrada(Long inventarioId, EntradaStockRequest request) {
        Inventario insumo = inventarioRepository.findById(inventarioId)
                .orElseThrow(() -> new EntityNotFoundException("Inventario no encontrado con id: " + inventarioId));
        if (request == null || request.getCantidad() == null || request.getCantidad().signum() <= 0) {
            throw new ValidacionException("La cantidad a ingresar debe ser mayor a cero");
        }
        if (request.getCostoUnitario() == null || request.getCostoUnitario().signum() < 0) {
            throw new ValidacionException("El costo unitario no puede ser negativo");
        }
        if (!insumo.getUnidadMedida().permiteDecimales()
                && request.getCantidad().stripTrailingZeros().scale() > 0) {
            throw new ValidacionException("La unidad " + insumo.getUnidadMedida() + " solo admite cantidades enteras");
        }
        if (request.getCantidad().stripTrailingZeros().scale() > 3) {
            throw new ValidacionException("La cantidad admite como máximo 3 decimales");
        }

        BigDecimal stockActual = insumo.getStock();
        insumo.setStock((stockActual != null ? stockActual : BigDecimal.ZERO).add(request.getCantidad()));
        insumo.setPrecioCosto(request.getCostoUnitario().setScale(0, RoundingMode.HALF_UP));
        inventarioRepository.save(insumo);

        MovimientoStock mov = new MovimientoStock();
        mov.setInventario(insumo);
        mov.setTipo(TipoMovimientoStock.ENTRADA);
        mov.setCantidad(request.getCantidad());
        mov.setCostoUnitario(request.getCostoUnitario());
        mov.setFecha(LocalDateTime.now());
        mov.setMotivo(request.getMotivo() != null && !request.getMotivo().isBlank()
                ? request.getMotivo().trim() : "Entrada de stock");
        movimientoRepository.save(mov);
    }
}
