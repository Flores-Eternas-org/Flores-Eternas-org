package flores.eternas.backend.services;

import flores.eternas.backend.dto.ClienteDetalleDTO;
import flores.eternas.backend.dto.ClienteResumenDTO;
import flores.eternas.backend.dto.PedidoResponseDTO;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.Persona;
import flores.eternas.backend.repository.PedidoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ClienteAdminService {

    private final PedidoRepository pedidoRepository;
    private final PedidoService pedidoService;

    public ClienteAdminService(PedidoRepository pedidoRepository, PedidoService pedidoService) {
        this.pedidoRepository = pedidoRepository;
        this.pedidoService = pedidoService;
    }

    @Transactional(readOnly = true)
    public List<ClienteResumenDTO> listarClientes(LocalDate desde, LocalDate hasta, String q) {
        List<Pedido> pedidos = filtrarPedidos(desde, hasta);
        Map<String, List<Pedido>> agrupados = agruparPorCliente(pedidos);

        String filtro = q != null ? q.trim().toLowerCase(Locale.ROOT) : "";
        List<ClienteResumenDTO> resultado = new ArrayList<>();
        for (Map.Entry<String, List<Pedido>> entry : agrupados.entrySet()) {
            ClienteResumenDTO resumen = construirResumen(entry.getKey(), entry.getValue());
            if (!filtro.isEmpty()) {
                boolean coincide = (resumen.getEmail() != null && resumen.getEmail().toLowerCase(Locale.ROOT).contains(filtro))
                        || (resumen.getNombre() != null && resumen.getNombre().toLowerCase(Locale.ROOT).contains(filtro))
                        || (resumen.getCedula() != null && resumen.getCedula().contains(filtro))
                        || (resumen.getTelefono() != null && resumen.getTelefono().contains(filtro));
                if (!coincide) {
                    continue;
                }
            }
            resultado.add(resumen);
        }

        resultado.sort(Comparator.comparing(ClienteResumenDTO::getTotalGastado,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return resultado;
    }

    @Transactional(readOnly = true)
    public ClienteDetalleDTO obtenerCliente(String email) {
        String clave = normalizarClave(email);
        if (clave == null) {
            throw new EntityNotFoundException("Cliente no encontrado");
        }
        List<Pedido> pedidos = pedidoRepository.findAllByOrderByFechaCreacionDesc()
                .stream()
                .filter(p -> clave.equals(clavePedido(p)))
                .collect(Collectors.toList());
        if (pedidos.isEmpty()) {
            throw new EntityNotFoundException("Cliente no encontrado: " + email);
        }
        ClienteResumenDTO resumen = construirResumen(clave, pedidos);
        List<PedidoResponseDTO> detalle = pedidos.stream()
                .map(pedidoService::mapearPedido)
                .collect(Collectors.toList());
        return new ClienteDetalleDTO(resumen, detalle);
    }

    private List<Pedido> filtrarPedidos(LocalDate desde, LocalDate hasta) {
        List<Pedido> todos = pedidoRepository.findAllByOrderByFechaCreacionDesc();
        if (desde == null && hasta == null) {
            return todos;
        }
        LocalDateTime inicio = desde != null ? desde.atStartOfDay() : LocalDateTime.MIN;
        LocalDateTime fin = hasta != null ? hasta.atTime(LocalTime.MAX) : LocalDateTime.MAX;
        return todos.stream()
                .filter(p -> p.getFechaCreacion() != null
                        && !p.getFechaCreacion().isBefore(inicio)
                        && !p.getFechaCreacion().isAfter(fin))
                .collect(Collectors.toList());
    }

    private Map<String, List<Pedido>> agruparPorCliente(List<Pedido> pedidos) {
        Map<String, List<Pedido>> agrupados = new LinkedHashMap<>();
        for (Pedido pedido : pedidos) {
            String clave = clavePedido(pedido);
            if (clave == null) continue;
            agrupados.computeIfAbsent(clave, k -> new ArrayList<>()).add(pedido);
        }
        return agrupados;
    }

    private ClienteResumenDTO construirResumen(String clave, List<Pedido> pedidos) {
        String nombre = null;
        String cedula = null;
        String telefono = null;
        String direccion = null;
        String email = null;
        BigDecimal totalGastado = BigDecimal.ZERO;
        long pagados = 0;
        LocalDateTime primera = null;
        LocalDateTime ultima = null;

        for (Pedido pedido : pedidos) {
            if (email == null && pedido.getEmailCliente() != null && !pedido.getEmailCliente().isBlank()) {
                email = pedido.getEmailCliente();
            }
            Persona persona = pedido.getCliente();
            if (persona != null) {
                if (nombre == null && persona.getNombreCliente() != null) nombre = persona.getNombreCliente();
                if (cedula == null && persona.getCedula() != null) cedula = persona.getCedula();
                if (telefono == null && persona.getTelefono() != null) telefono = persona.getTelefono();
            }
            if (direccion == null && pedido.getDireccionEntrega() != null) direccion = pedido.getDireccionEntrega();

            BigDecimal pagado = pedido.getMontoPagado() != null ? pedido.getMontoPagado() : BigDecimal.ZERO;
            totalGastado = totalGastado.add(pagado);
            if (pagado.signum() > 0) {
                pagados++;
            }
            if (pedido.getFechaCreacion() != null) {
                if (primera == null || pedido.getFechaCreacion().isBefore(primera)) {
                    primera = pedido.getFechaCreacion();
                }
                if (ultima == null || pedido.getFechaCreacion().isAfter(ultima)) {
                    ultima = pedido.getFechaCreacion();
                }
            }
        }

        if (email == null) {
            email = clave;
        }
        BigDecimal ticketPromedio = pagados > 0
                ? totalGastado.divide(BigDecimal.valueOf(pagados), 0, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return new ClienteResumenDTO(email, nombre, cedula, telefono, direccion,
                pedidos.size(), pagados, totalGastado, ticketPromedio, primera, ultima);
    }

    private String clavePedido(Pedido pedido) {
        String email = normalizarClave(pedido.getEmailCliente());
        if (email != null) {
            return email;
        }
        Persona persona = pedido.getCliente();
        if (persona != null && persona.getCedula() != null && !persona.getCedula().isBlank()) {
            return "cedula:" + persona.getCedula().trim();
        }
        if (persona != null && persona.getNombreCliente() != null && !persona.getNombreCliente().isBlank()) {
            return "nombre:" + persona.getNombreCliente().trim().toLowerCase(Locale.ROOT);
        }
        return null;
    }

    private String normalizarClave(String valor) {
        if (valor == null || valor.isBlank()) return null;
        return valor.trim().toLowerCase(Locale.ROOT);
    }
}
