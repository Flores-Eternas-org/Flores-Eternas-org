package flores.eternas.backend.config;

import flores.eternas.backend.model.*;
import flores.eternas.backend.model.enums.Rol;
import flores.eternas.backend.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Order(1)
public class DataSeeder implements CommandLineRunner {

    private final CategoriaRamoRepository categoriaRamoRepository;
    private final TipoFlorRepository tipoFlorRepository;
    private final ColorFlorRepository colorFlorRepository;
    private final RamoRepository ramoRepository;
    private final UsuarioRepository usuarioRepository;
    private final LocalRepository localRepository;
    private final PasswordEncoder passwordEncoder;
    private final TipoFlorPrecioRepository tipoFlorPrecioRepository;
    private final ZonaEnvioRepository zonaEnvioRepository;

    public DataSeeder(CategoriaRamoRepository categoriaRamoRepository,
                      TipoFlorRepository tipoFlorRepository,
                      ColorFlorRepository colorFlorRepository,
                      RamoRepository ramoRepository,
                      UsuarioRepository usuarioRepository,
                      LocalRepository localRepository,
                      PasswordEncoder passwordEncoder,
                      TipoFlorPrecioRepository tipoFlorPrecioRepository,
                      ZonaEnvioRepository zonaEnvioRepository) {
        this.categoriaRamoRepository = categoriaRamoRepository;
        this.tipoFlorRepository = tipoFlorRepository;
        this.colorFlorRepository = colorFlorRepository;
        this.ramoRepository = ramoRepository;
        this.usuarioRepository = usuarioRepository;
        this.localRepository = localRepository;
        this.passwordEncoder = passwordEncoder;
        this.tipoFlorPrecioRepository = tipoFlorPrecioRepository;
        this.zonaEnvioRepository = zonaEnvioRepository;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            Persona persona = new Persona();
            persona.setNombreCliente("Admin Flores Eternas");

            Usuario admin = new Usuario();
            admin.setCorreoElectronico("admin@floreseternas.com");
            admin.setContrasena(passwordEncoder.encode("admin123"));
            admin.setPersona(persona);
            admin.setRol(Rol.ADMIN);

            usuarioRepository.save(admin);
        }

        if (localRepository.count() == 0) {
            Local localPrincipal = new Local();
            localPrincipal.setNombreLocal("Local Principal — Palmira");
            localPrincipal.setDireccion("Calle 25 #28-32, Palmira");
            localPrincipal.setCiudad("Palmira");
            localPrincipal.setRegion("Valle del Cauca");
            localPrincipal.setActivo(true);
            localPrincipal.setLatitud(new BigDecimal("3.5353000"));
            localPrincipal.setLongitud(new BigDecimal("-76.3036000"));
            localRepository.save(localPrincipal);
        }

        if (zonaEnvioRepository.count() == 0) {
            String[] barriosCercanos = {
                    "Centro", "El Prado", "La Merced", "Las Delicias", "Santa Bárbara",
                    "Versalles", "La Rivera", "Sesquicentenario", "Antonio Nariño", "La Emilia"
            };
            String[] barriosLejanos = {
                    "Llano Grande", "La Reforma", "Coronado", "Zamorano", "Rozo",
                    "El Bosque", "La Floresta", "Los Naranjos", "San Pedro", "Alameda"
            };
            for (String barrio : barriosCercanos) {
                guardarZona(barrio, new BigDecimal("5000"));
            }
            for (String barrio : barriosLejanos) {
                guardarZona(barrio, new BigDecimal("6000"));
            }
        }

        if (categoriaRamoRepository.count() > 0) {
            return;
        }

        CategoriaRamo predefinidos = new CategoriaRamo();
        predefinidos.setDescripcionCategoriaRamo("Predefinidos");
        categoriaRamoRepository.save(predefinidos);

        CategoriaRamo temporada = new CategoriaRamo();
        temporada.setDescripcionCategoriaRamo("Temporada");
        categoriaRamoRepository.save(temporada);

        TipoFlor rosa = new TipoFlor();
        rosa.setDescripcionFlor("Rosa");
        rosa.setPrecioUnidad(new BigDecimal("5000"));
        rosa.setPorcentajePorMayor(new BigDecimal("10"));
        rosa = tipoFlorRepository.save(rosa);
        agregarPrecioBase(rosa, rosa.getPrecioUnidad());

        TipoFlor girasol = new TipoFlor();
        girasol.setDescripcionFlor("Girasol");
        girasol.setPrecioUnidad(new BigDecimal("4000"));
        girasol.setPorcentajePorMayor(new BigDecimal("10"));
        girasol = tipoFlorRepository.save(girasol);
        agregarPrecioBase(girasol, girasol.getPrecioUnidad());

        TipoFlor tulipan = new TipoFlor();
        tulipan.setDescripcionFlor("Tulipán");
        tulipan.setPrecioUnidad(new BigDecimal("6000"));
        tulipan.setPorcentajePorMayor(new BigDecimal("15"));
        tulipan = tipoFlorRepository.save(tulipan);
        agregarPrecioBase(tulipan, tulipan.getPrecioUnidad());

        TipoFlor lirio = new TipoFlor();
        lirio.setDescripcionFlor("Lirio");
        lirio.setPrecioUnidad(new BigDecimal("5000"));
        lirio.setPorcentajePorMayor(new BigDecimal("10"));
        lirio = tipoFlorRepository.save(lirio);
        agregarPrecioBase(lirio, lirio.getPrecioUnidad());

        ColorFlor rojo = new ColorFlor();
        rojo.setDescripcionColor("Rojo");
        colorFlorRepository.save(rojo);

        ColorFlor blanco = new ColorFlor();
        blanco.setDescripcionColor("Blanco");
        colorFlorRepository.save(blanco);

        ColorFlor amarillo = new ColorFlor();
        amarillo.setDescripcionColor("Amarillo");
        colorFlorRepository.save(amarillo);

        ColorFlor rosado = new ColorFlor();
        rosado.setDescripcionColor("Rosado");
        colorFlorRepository.save(rosado);

        Ramo ramo1 = new Ramo();
        ramo1.setNombreRamo("Ramo Clásico Rosado");
        ramo1.setDescripcionCorta("Elegante ramo de rosas rosadas");
        ramo1.setDescripcionRamo("Un hermoso ramo compuesto por una docena de rosas rosadas cuidadosamente seleccionadas. Ideal para cumpleaños, aniversarios o simplemente para alegrar el día de alguien especial. Incluye envoltura decorativa y moño.");
        ramo1.setPrecioRamo(new BigDecimal("45000"));
        ramo1.setFotoRamo("https://res.cloudinary.com/demo/image/upload/v1/ramos/ramo-clasico-rosado");
        ramo1.setDisponible(true);
        ramo1.setCategoriaRamo(predefinidos);

        DetalleRamo detalle1 = new DetalleRamo();
        detalle1.setCantidad(12);
        detalle1.setTipoFlor(rosa);
        detalle1.setColorFlor(rosado);
        detalle1.setRamo(ramo1);
        ramo1.setDetallesRamo(List.of(detalle1));

        ramoRepository.save(ramo1);

        Ramo ramo2 = new Ramo();
        ramo2.setNombreRamo("Ramo Primaveral");
        ramo2.setDescripcionCorta("Mezcla alegre de girasoles y tulipanes");
        ramo2.setDescripcionRamo("Un ramo vibrante que combina girasoles amarillos con tulipanes blancos, perfecto para celebrar la llegada de la primavera. Incluye follaje decorativo y cinta de yute.");
        ramo2.setPrecioRamo(new BigDecimal("48000"));
        ramo2.setFotoRamo("https://res.cloudinary.com/demo/image/upload/v1/ramos/ramo-primaveral");
        ramo2.setDisponible(true);
        ramo2.setCategoriaRamo(predefinidos);

        DetalleRamo detalle2a = new DetalleRamo();
        detalle2a.setCantidad(5);
        detalle2a.setTipoFlor(girasol);
        detalle2a.setColorFlor(amarillo);
        detalle2a.setRamo(ramo2);

        DetalleRamo detalle2b = new DetalleRamo();
        detalle2b.setCantidad(5);
        detalle2b.setTipoFlor(tulipan);
        detalle2b.setColorFlor(blanco);
        detalle2b.setRamo(ramo2);

        ramo2.setDetallesRamo(List.of(detalle2a, detalle2b));

        ramoRepository.save(ramo2);

        Ramo ramo3 = new Ramo();
        ramo3.setNombreRamo("Ramo San Valentín");
        ramo3.setDescripcionCorta("Rosas rojas en un arreglo de corazón");
        ramo3.setDescripcionRamo("El ramo perfecto para el día del amor. Veinticuatro rosas rojas dispuestas en forma de corazón, con detalles de baby breath y lazo rojo satinado. Incluye tarjeta personalizable.");
        ramo3.setPrecioRamo(new BigDecimal("85000"));
        ramo3.setFotoRamo("https://res.cloudinary.com/demo/image/upload/v1/ramos/ramo-san-valentin");
        ramo3.setDisponible(true);
        ramo3.setCategoriaRamo(temporada);

        DetalleRamo detalle3 = new DetalleRamo();
        detalle3.setCantidad(24);
        detalle3.setTipoFlor(rosa);
        detalle3.setColorFlor(rojo);
        detalle3.setRamo(ramo3);
        ramo3.setDetallesRamo(List.of(detalle3));

        ramoRepository.save(ramo3);

        Ramo ramo4 = new Ramo();
        ramo4.setNombreRamo("Lirios Elegance");
        ramo4.setDescripcionCorta("Ramo minimalista de lirios blancos");
        ramo4.setDescripcionRamo("Un ramo sofisticado de lirios blancos, ideal para eventos formales o como centro de mesa. Incluye jarrón de vidrio y base de espuma floral.");
        ramo4.setPrecioRamo(new BigDecimal("62000"));
        ramo4.setFotoRamo("https://res.cloudinary.com/demo/image/upload/v1/ramos/lirios-elegance");
        ramo4.setDisponible(true);
        ramo4.setCategoriaRamo(predefinidos);

        DetalleRamo detalle4 = new DetalleRamo();
        detalle4.setCantidad(10);
        detalle4.setTipoFlor(lirio);
        detalle4.setColorFlor(blanco);
        detalle4.setRamo(ramo4);
        ramo4.setDetallesRamo(List.of(detalle4));

        ramoRepository.save(ramo4);
    }

    private void guardarZona(String barrio, BigDecimal precio) {
        ZonaEnvio zona = new ZonaEnvio();
        zona.setBarrio(barrio);
        zona.setCiudad("Palmira");
        zona.setPrecioDomicilio(precio);
        zona.setActivo(true);
        zonaEnvioRepository.save(zona);
    }

    private void agregarPrecioBase(TipoFlor flor, BigDecimal precio) {
        if (precio == null || tipoFlorPrecioRepository.findByTipoFlorIdOrderByCantidadAsc(flor.getId()).size() > 0) {
            return;
        }
        TipoFlorPrecio tier = new TipoFlorPrecio();
        tier.setTipoFlor(flor);
        tier.setCantidad(1);
        tier.setPrecio(precio);
        tipoFlorPrecioRepository.save(tier);
    }
}