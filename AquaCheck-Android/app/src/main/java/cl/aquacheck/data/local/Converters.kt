package cl.aquacheck.data.local

// ARCHIVO: Convierte enums a texto para que Room pueda guardarlos.

import androidx.room.TypeConverter
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.FuncionBuzo
import cl.aquacheck.model.Resultado

/** Room solo guarda tipos simples; los enum se guardan como texto. */
class Converters {
    @TypeConverter
    fun deEstado(estado: EstadoItem): String = estado.name

    @TypeConverter
    fun aEstado(texto: String): EstadoItem = EstadoItem.valueOf(texto)

    @TypeConverter
    fun deResultado(resultado: Resultado?): String? = resultado?.name

    @TypeConverter
    fun aResultado(texto: String?): Resultado? = texto?.let { Resultado.valueOf(it) }

    @TypeConverter
    fun deCategoria(categoria: CategoriaBuzo): String = categoria.name

    @TypeConverter
    fun aCategoria(texto: String): CategoriaBuzo = CategoriaBuzo.valueOf(texto)

    @TypeConverter
    fun deFuncion(funcion: FuncionBuzo): String = funcion.name

    @TypeConverter
    fun aFuncion(texto: String): FuncionBuzo = FuncionBuzo.valueOf(texto)
}
