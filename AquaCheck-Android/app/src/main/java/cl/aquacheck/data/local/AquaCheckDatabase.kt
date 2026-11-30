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
    entities = [PreChequeo::class, ItemChequeo::class, Participante::class, PasoAst::class, Buzo::class, HistorialCache::class],
    version = 9,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AquaCheckDatabase : RoomDatabase() {

    abstract fun dao(): PreChequeoDao
    abstract fun buzoDao(): BuzoDao
    abstract fun historialCacheDao(): HistorialCacheDao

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

        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN remotoId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN syncOwner TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN syncEstado TEXT NOT NULL DEFAULT 'LOCAL'")
                db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN syncMensaje TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE pre_chequeos SET syncEstado='LEGADO', syncMensaje='Registro anterior sin validación del servidor' WHERE cerrado=1")
                val equipos = listOf("Aletas (evidencia)" to "Equipamiento del buzo", "Dispositivo Census (evidencia)" to "Equipamiento del buzo", "Maleta de suministro de aire (evidencia)" to "Compresor y suministro de aire", "Filtros del compresor (evidencia)" to "Compresor y suministro de aire")
                for ((nombre,categoria) in equipos) db.execSQL("INSERT INTO items_chequeo(preChequeoId,participanteId,categoria,nombre,critico,estado,observacion,fotoUri) SELECT id,NULL,?,?,1,'PENDIENTE','','' FROM pre_chequeos WHERE cerrado=0", arrayOf(categoria,nombre))
                db.execSQL("UPDATE pre_chequeos SET checklistConfirmado=0 WHERE cerrado=0")
            }
        }

        private val MIGRACION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("ALTER TABLE buzos ADD COLUMN imc REAL") }
        }

        private val MIGRACION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS historial_cache (ambito TEXT NOT NULL, clave TEXT NOT NULL, json TEXT NOT NULL, actualizado INTEGER NOT NULL, PRIMARY KEY(ambito, clave))")
            }
        }

        private val MIGRACION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for (campo in listOf("asistente", "tablaReferencia", "referenciaPlan", "confirmacionesAst")) db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN $campo TEXT NOT NULL DEFAULT ''")
                for (campo in listOf("tiempoPrevisto", "planRevisado")) db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN $campo INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRACION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pasos_ast ADD COLUMN riesgo TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pre_chequeos ADD COLUMN limiteReferencia INTEGER NOT NULL DEFAULT 0")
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
                ).addMigrations(MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6, MIGRACION_6_7, MIGRACION_7_8, MIGRACION_8_9).fallbackToDestructiveMigration(true).build().also { instancia = it }
            }
    }
}
