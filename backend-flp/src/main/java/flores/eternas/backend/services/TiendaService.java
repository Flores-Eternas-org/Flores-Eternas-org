package flores.eternas.backend.services;

import flores.eternas.backend.dto.TiendaEstadoDTO;
import flores.eternas.backend.model.ConfiguracionTienda;
import flores.eternas.backend.repository.ConfiguracionTiendaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Transactional
public class TiendaService {

    private final ConfiguracionTiendaRepository repository;

    public TiendaService(ConfiguracionTiendaRepository repository) {
        this.repository = repository;
    }

    private ConfiguracionTienda obtenerEntidad() {
        return repository.findFirstByOrderByIdAsc().orElseGet(() -> {
            ConfiguracionTienda config = new ConfiguracionTienda();
            config.setVentasActivas(true);
            config.setActualizadoEn(LocalDateTime.now());
            return repository.save(config);
        });
    }

    @Transactional(readOnly = true)
    public TiendaEstadoDTO obtenerEstado() {
        ConfiguracionTienda config = repository.findFirstByOrderByIdAsc().orElse(null);
        if (config == null) {
            return new TiendaEstadoDTO(true, null);
        }
        return new TiendaEstadoDTO(config.isVentasActivas(), config.getMensajePausa());
    }

    @Transactional(readOnly = true)
    public boolean ventasActivas() {
        ConfiguracionTienda config = repository.findFirstByOrderByIdAsc().orElse(null);
        return config == null || config.isVentasActivas();
    }

    @Transactional(readOnly = true)
    public String mensajePausaSiAplica() {
        ConfiguracionTienda config = repository.findFirstByOrderByIdAsc().orElse(null);
        if (config == null || config.isVentasActivas()) {
            return null;
        }
        return config.getMensajePausa();
    }

    public TiendaEstadoDTO cambiarVentas(boolean activas, String mensajePausa) {
        ConfiguracionTienda config = obtenerEntidad();
        config.setVentasActivas(activas);
        if (mensajePausa != null) {
            String limpio = mensajePausa.trim();
            config.setMensajePausa(limpio.isEmpty() ? null : limpio);
        } else if (activas) {
            config.setMensajePausa(null);
        }
        config.setActualizadoEn(LocalDateTime.now());
        ConfiguracionTienda guardada = repository.save(config);
        return new TiendaEstadoDTO(guardada.isVentasActivas(), guardada.getMensajePausa());
    }
}
