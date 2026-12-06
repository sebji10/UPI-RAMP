package com.ipn.upiicsa.upiramp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [RampEntity::class, RampCommentEntity::class],
    version = 35,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun rampDao(): RampDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "upi_ramp_v1.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(SeedDatabaseCallback(appContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class SeedDatabaseCallback(
            private val appContext: Context
        ) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    getInstance(appContext)
                        .rampDao()
                        .insertRamps(initial29UpiicsaRamps())
                }
            }
        }

        private fun buildSeedRamp(
            num: Int,
            name: String,
            buildingRef: String,
            buildingSide: String,
            normX: Double,
            normY: Double,
            orientation: RampOrientation,
            status: RampStatus,
            description: String,
            lengthMeters: Double = 8.5
        ): RampEntity {
            val code = String.format(Locale.US, "R-%02d", num)
            val fileNum = String.format(Locale.US, "%02d", num)
            val (start, end) = UpiicsaMapGeometry.straightSegment(normX, normY, orientation, lengthMeters)
            return RampEntity(
                id = "seed-ramp-$fileNum",
                code = code,
                name = name,
                buildingRef = buildingRef,
                buildingSide = buildingSide,
                orientation = orientation.name,
                description = description,
                startLat = start.latitude,
                startLng = start.longitude,
                endLat = end.latitude,
                endLng = end.longitude,
                status = status.name,
                photoUri = "file:///android_asset/ramps/rampa_$fileNum.webp"
            )
        }

        fun initial29UpiicsaRamps(): List<RampEntity> = listOf(
            // 01 - 02: Zona Noroeste (Calle Resina y Estacionamiento NW)
            buildSeedRamp(
                1, "Acceso Estacionamiento Noroeste", "Estacionamiento Noroeste", "Andador entre Jardineras",
                0.108, 0.116, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa vertical de incorporación desde cajones del estacionamiento noroeste.",
                lengthMeters = 11.0
            ),
            buildSeedRamp(
                2, "Acceso Estacionamiento Noroeste", "Estacionamiento Noroeste", "Extremo Derecho",
                0.209, 0.119, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Conexión peatonal junto al cajón accesible hacia andador de aulas.",
                lengthMeters = 11.0
            ),

            // 03 - 04: Edificio Aulas Norte-Oeste / Laboratorios Ligeros (Calle Canela)
            buildSeedRamp(
                3, "Aulas Norte-Oeste Izquierda", "Laboratorios Ligeros", "(Izquierda)",
                0.264, 0.131, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Acceso al módulo izquierdo de aulas norte-oeste.",
                lengthMeters = 12.3
            ),
            buildSeedRamp(
                4, "Aulas Norte-Oeste Derecha", "Laboratorio Ligeros", "(Derecha)",
                0.321, 0.131, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Acceso al módulo derecho del bloque norte-oeste.",
                lengthMeters = 12.3
            ),

            // 05 - 07: Edificio Alargado Central-Norte (Calle Canela)
            buildSeedRamp(
                5, "Acceso Estacionamiento Noroeste", "Edificio Ciencias Sociales", "Costado Derecho",
                0.415, 0.135, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa junto al estacionamiento central de Calle Canela."
            ),
            buildSeedRamp(
                6, "Aulas Norte-Oeste Izquierda", "Edificio Ciencias Sociales", "(Izquierda)",
                0.478, 0.145, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Conexión hacia el pasillo principal norte."
            ),
            buildSeedRamp(
                7, "Aulas Norte-Oeste Derecha", "Edificio Ciencias Sociales", "(Derecha)",
                0.556, 0.145, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa de acceso al ala oriente del edificio."
            ),

            // 08 - 09: Estacionamiento Noreste (Calle Canela)
            buildSeedRamp(
                8, "Acceso Estacionamiento Noreste", "Estacionamiento Noreste", "(Izquierdo)",
                0.611, 0.112, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Esquina suroeste del estacionamiento.",
                lengthMeters = 9.5
            ),
            buildSeedRamp(
                9, "Acceso Estacionamiento Noreste", "Estacionamiento Noreste", "(Derecha)",
                0.758, 0.121, RampOrientation.VERTICAL, RampStatus.MODERADO,
                "Rampa junto a cajones accesibles del estacionamiento noreste; presenta desgaste moderado.",
                lengthMeters = 8.8
            ),

            buildSeedRamp(
                10, "Acceso Zona Deportiva", "Gimnasio", "(Derecha)",
                0.905, 0.174, RampOrientation.VERTICAL, RampStatus.MODERADO,
                "Paso hacia el campo y canchas deportivas; presenta desgaste moderado.",
                lengthMeters = 7.0
            ),
            buildSeedRamp(
                11, "Acceso Gimnasio", "Gimnasio", "(Izquierda)",
                0.909, 0.098, RampOrientation.HORIZONTAL, RampStatus.BUENO,
                "Rampa lateral izquierda hacia Gimnasio",
                lengthMeters = 6.5
            ),
            buildSeedRamp(
                12, "Acceso Gimnasio", "Gimnasio", "(Derecha)",
                0.909, 0.056, RampOrientation.HORIZONTAL, RampStatus.BUENO,
                "Rampa lateral derecha hacia Gimnasio",
                lengthMeters = 6.5
            ),
            buildSeedRamp(
                13, "Acceso Estacionamiento Noreste", "Gimnasio", "(Derecha)",
                0.928, 0.038, RampOrientation.HORIZONTAL, RampStatus.BUENO,
                "Rampa en el extremo norte dentro de esquina Canela y Añil."
            ),

            // 14 - 16: Explanada Central y Edificios Centrales
            buildSeedRamp(
                14, "Acceso Biblioteca/Aulas", "Edificio Actividades Culturales", "(Derecha)",
                0.662, 0.208, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa hacia el andador norte.",
                lengthMeters = 9.5
            ),
            buildSeedRamp(
                15, "Acceso Cafetería/Aulas", "Edificio Actividades Culturales", "(Izquierda)",
                0.573, 0.308, RampOrientation.HORIZONTAL, RampStatus.MODERADO,
                "Acceso principal desde la Explanada Central; presenta desgaste moderado."
            ),
            buildSeedRamp(
                16, "Explanada Poniente", "Edificio Gobierno", "(Izquierda)",
                0.495, 0.382, RampOrientation.HORIZONTAL, RampStatus.BUENO,
                "Cruce principal hacia la glorieta de la Explanada."
            ),

            buildSeedRamp(
                17, "Aulas Centro-Oeste", "Edificio Básicas", "(Derecha)",
                0.318, 0.301, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Entrada hacia las sillas de estudio.",
                lengthMeters = 11.3
            ),
            buildSeedRamp(
                18, "Aulas Centro-Oeste", "Edificio Básicas", "(Izquierda)",
                0.267, 0.301, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Entrada hacia la cafetería",
                lengthMeters = 11.3
            ),
            buildSeedRamp(
                19, "Aulas Centro-Oeste", "Edificio Básicas", "(Centro)",
                0.289, 0.207, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa interna entre alas del edificio.",
                lengthMeters = 10.5
            ),

            // 20, 25, 26: Edificio Horizontal Sur / Ingeniería (Eje 4 Sur Av. Té)
            buildSeedRamp(
                20, "Aulas Centro-Este", "Edificio Ingeniería", "(Centro)",
                0.750, 0.532, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa centro-este hacia el andador de jardines.",
                lengthMeters = 7.0
            ),
            buildSeedRamp(
                25, "Aulas Centro-Este", "Edificio Ingeniería", "(Izquierda)",
                0.715, 0.617, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa hacia estacionamiento sur-oeste.",
                lengthMeters = 6.5
            ),
            buildSeedRamp(
                26, "Aulas Centro-Este", "Edificio Ingeniería", "(Derecha)",
                0.799, 0.617, RampOrientation.VERTICAL, RampStatus.BUENO,
                "Rampa hacia estacionamiento sur-oeste.",
                lengthMeters = 6.5
            ),
            // 21 - 24, 27 - 29: Edificio Largo Sureste (Calle Sur 187)
            buildSeedRamp(
                21, "Aulas Este", "Edificio Laboratorios Pesados", "(Centro)",
                0.866, 0.555, RampOrientation.HORIZONTAL, RampStatus.BUENO,
                "Rampa de acceso superior hacia el andador interior sureste.",
                lengthMeters = 5.5
            ),
            buildSeedRamp(
                22, "Aulas Este", "Edificio Laboratorios Pesados", "(Derecha)",
                0.9368, 0.543, RampOrientation.HORIZONTAL, RampStatus.MODERADO,
                "Rampa lateral derecha junto al edificio; presenta desgaste moderado.",
                lengthMeters = 1.8
            ),
            buildSeedRamp(
                23, "Acceso Estacionamiento Sur-Este", "Edificio Laboratorios Pesados", "(Derecha)",
                0.9420, 0.543, RampOrientation.HORIZONTAL, RampStatus.MODERADO,
                "Rampa de incorporación en estacionamiento sur-este; presenta desgaste moderado.",
                lengthMeters = 3.0
            ),
            buildSeedRamp(
                24, "Acceso Estacionamiento Sur-Este", "Edificio aboratorios Pesados", "Costado Derecho (Derecha)",
                0.945, 0.510, RampOrientation.HORIZONTAL, RampStatus.MALO,
                "Rampa superior hacia estacionamiento sur-este; superficie deteriorada, requiere reparación.",
                lengthMeters = 3.5
            ),
            buildSeedRamp(
                27, "Aulas Este", "Edificio aboratorios Pesados", "(Centro)",
                0.867, 0.733, RampOrientation.HORIZONTAL, RampStatus.BUENO,
                "Rampa de acceso inferior hacia el andador interior sureste.",
                lengthMeters = 5.5
            ),
            buildSeedRamp(
                28, "Aulas Este", "Edificio aboratorios Pesados", "(Izquierda)",
                0.9371, 0.768, RampOrientation.HORIZONTAL, RampStatus.MALO,
                "Rampa lateral izquierda junto al edificio; superficie deteriorada, requiere reparación.",
                lengthMeters = 1.4
            ),
            buildSeedRamp(
                29, "Acceso Estacionamiento Sur-Este", "Edificio aboratorios Pesados", "(Izquierda)",
                0.9420, 0.768, RampOrientation.HORIZONTAL, RampStatus.BUENO,
                "Rampa de incorporación junto al cajón accesible en estacionamiento Sur 187.",
                lengthMeters = 3.0
            )
        )
    }
}