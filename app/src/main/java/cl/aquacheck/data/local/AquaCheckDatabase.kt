package cl.aquacheck.data.local

// ARCHIVO: Base de datos Room (SQLite) con acceso único a toda la app.

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.aquacheck.model.Buzo
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.PasoAst
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo

@Database(
    entities = [PreChequeo::class, ItemChequeo::class, Participante::class, PasoAst::class, Buzo::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AquaCheckDatabase : RoomDatabase() {

    abstract fun dao(): PreChequeoDao
    abstract fun buzoDao(): BuzoDao

    companion object {
        @Volatile
        private var instancia: AquaCheckDatabase? = null

        /** Versión 4: se agrega el bloqueo del checklist. Conserva los registros existentes. */
        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN checklistConfirmado INTEGER NOT NULL DEFAULT 0")
                // Las faenas ya registradas tenían el checklist definitivo
                db.execSQL("UPDATE pre_chequeos SET checklistConfirmado = 1 WHERE cerrado = 1")
            }
        }

        /**
         * La versión 3 cambia la estructura de las faenas (varios buzos por faena, AST y evidencias generales).
         * Como todavía no hay registros de producción, al actualizar desde una versión anterior se recrean las tablas.
         */
        fun obtener(context: Context): AquaCheckDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AquaCheckDatabase::class.java,
                    "aquacheck.db"
                ).addMigrations(MIGRACION_3_4).fallbackToDestructiveMigration(true).build().also { instancia = it }
            }
    }
}
