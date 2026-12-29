package flores.eternas.backend.model.enums;

/**
 * Unidad de medida de un insumo del inventario.
 * UNIDAD y PAR solo admiten cantidades enteras; el resto admite hasta 3 decimales.
 * @author santiago
 */
public enum UnidadMedida {
    UNIDAD,
    PAR,
    HOJA,
    METRO,
    CENTIMETRO,
    GRAMO,
    KILOGRAMO,
    MILILITRO,
    LITRO,
    ROLLO;

    public boolean permiteDecimales() {
        return this != UNIDAD && this != PAR;
    }
}
