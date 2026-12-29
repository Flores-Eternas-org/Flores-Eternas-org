package flores.eternas.backend.model.enums;

/**
 * Unidad de medida de un insumo del inventario.
 * UNIDAD solo admite cantidades enteras; las demas admiten hasta 3 decimales
 * para permitir fracciones como 1/20 de pliego o 1/4 de hoja.
 * @author santiago
 */
public enum UnidadMedida {
    UNIDAD,
    PLIEGO,
    HOJA,
    METRO,
    CENTIMETRO,
    GRAMO,
    KILOGRAMO;

    public boolean permiteDecimales() {
        return this != UNIDAD;
    }
}
