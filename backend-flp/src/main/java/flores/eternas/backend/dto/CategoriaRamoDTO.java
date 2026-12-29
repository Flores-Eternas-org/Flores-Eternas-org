package flores.eternas.backend.dto;

import lombok.Getter;
import lombok.Setter;

//Santiago Montenegro HU6
@Getter
@Setter
public class CategoriaRamoDTO {

    private Long id;
    private String descripcionCategoriaRamo;
    private String color;

    public CategoriaRamoDTO() {}

    public CategoriaRamoDTO(Long id, String descripcionCategoriaRamo) {
        this(id, descripcionCategoriaRamo, null);
    }

    public CategoriaRamoDTO(Long id, String descripcionCategoriaRamo, String color) {
        this.id = id;
        this.descripcionCategoriaRamo = descripcionCategoriaRamo;
        this.color = color;
    }
}
