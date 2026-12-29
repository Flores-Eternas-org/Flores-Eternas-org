package flores.eternas.backend.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import flores.eternas.backend.dto.InventarioDTO;
import tools.jackson.databind.json.JsonMapper;

/**
 * Verifica que Jackson no falle al deserializar primitivos omitidos o nulos
 * enviados desde el panel administrativo.
 *
 * @author santiago
 */
@SpringBootTest
@ActiveProfiles("test")
class JacksonConfigTest {

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void deserializaInventarioSinDisponibleEfectivo() throws Exception {
        String json = "{\"nombre\":\"Cinta\",\"precioCosto\":1000,\"stock\":5,"
                + "\"unidadMedida\":\"UNIDAD\",\"tipo\":\"INSUMO\"}";

        InventarioDTO dto = jsonMapper.readValue(json, InventarioDTO.class);

        assertNotNull(dto);
        assertFalse(dto.isDisponibleEfectivo());
    }

    @Test
    void deserializaInventarioConDisponibleEfectivoNulo() throws Exception {
        String json = "{\"nombre\":\"Cinta\",\"precioCosto\":1000,\"stock\":5,"
                + "\"unidadMedida\":\"UNIDAD\",\"tipo\":\"INSUMO\",\"disponibleEfectivo\":null}";

        InventarioDTO dto = jsonMapper.readValue(json, InventarioDTO.class);

        assertNotNull(dto);
        assertFalse(dto.isDisponibleEfectivo());
    }
}
