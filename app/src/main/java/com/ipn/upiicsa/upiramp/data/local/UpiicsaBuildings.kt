package com.ipn.upiicsa.upiramp.data.local

import android.location.Location
import com.google.android.gms.maps.model.LatLng
import java.text.Normalizer
import kotlin.math.cos
import kotlin.math.sin

data class CampusBuilding(
    val id: String,
    val name: String,
    val aliases: List<String>,
    val normX: Double,
    val normY: Double
) {
    val centerLatLng: LatLng
        get() = UpiicsaBuildings.normalizedToLatLng(normX, normY)
}

object UpiicsaBuildings {

    val ALL: List<CampusBuilding> = listOf(
        CampusBuilding(
            id = "gobierno",
            name = "Edificio de Gobierno",
            aliases = listOf("gobierno", "direccion", "administrativo", "plaza civica"),
            normX = 0.464,
            normY = 0.398
        ),
        CampusBuilding(
            id = "basicas",
            name = "Edificio Básicas",
            aliases = listOf("basicas", "edificio de basicas", "ciencias basicas", "cafeteria de basicas"),
            normX = 0.258,
            normY = 0.138
        ),
        CampusBuilding(
            id = "ligeros",
            name = "Laboratorios Ligeros",
            aliases = listOf("ligeros", "laboratorios ligeros", "lab ligeros", "labs ligeros"),
            normX = 0.282,
            normY = -0.030
        ),
        CampusBuilding(
            id = "sociales",
            name = "Edificio Ciencias Sociales",
            aliases = listOf("sociales", "ciencias sociales", "cienias sociales", "edificio sociales"),
            normX = 0.491,
            normY = -0.101
        ),
        CampusBuilding(
            id = "ingenieria",
            name = "Edificio Ingeniería",
            aliases = listOf("ingenieria", "edificio de ingenieria", "informatica", "industrial"),
            normX = 0.76,
            normY = 0.375
        ),
        CampusBuilding(
            id = "pesados",
            name = "Laboratorios Pesados",
            aliases = listOf("pesados", "lab pesados", "laboratorio pesado", "sur 187"),
            normX = 0.90,
            normY = 0.52
        ),
        CampusBuilding(
            id = "culturales",
            name = "Edificio Culturales",
            aliases = listOf("culturales", "edificio de culturales", "actividades culturales", "idiomas", "centro de idiomas"),
            normX = 0.615,
            normY = 0.143
        ),
        CampusBuilding(
            id = "graduados",
            name = "Edificio Graduados",
            aliases = listOf("graduados", "edificio de graduados", "posgrado", "sepi"),
            normX = 0.070,
            normY = 0.196
        ),
        CampusBuilding(
            id = "gimnasio",
            name = "Gimnasio",
            aliases = listOf("gimnasio", "edificio gimnasio", "deportes", "canchas"),
            normX = 0.911,
            normY = 0.072
        ),
    )

    val BUILDING_NAMES: List<String> = ALL.map { it.name }

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    /** Devuelve los edificios que coinciden con lo que el usuario escribe en el buscador */
    fun searchBuildings(query: String): List<CampusBuilding> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        return ALL.filter { building ->
            normalize(building.name).contains(q) ||
                    building.aliases.any { alias -> normalize(alias).contains(q) }
        }
    }

    /** Evalúa si una rampa coincide con la búsqueda (por código, nombre, edificio o alias sin acentos) */
    fun matchesRamp(ramp: RampEntity, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true

        val directMatch = normalize(ramp.code).contains(q) ||
                normalize(ramp.name).contains(q) ||
                normalize(ramp.buildingRef).contains(q) ||
                normalize(ramp.buildingSide).contains(q) ||
                normalize(ramp.description).contains(q)

        if (directMatch) return true

        val matchingBuildings = searchBuildings(q)
        return matchingBuildings.any { b ->
            val rampBuildingNorm = normalize(ramp.buildingRef)
            rampBuildingNorm.contains(normalize(b.name)) ||
                    b.aliases.any { alias -> rampBuildingNorm.contains(normalize(alias)) }
        }
    }

    /** Detecta automáticamente el edificio más cercano a unas coordenadas GPS o punto del mapa */
    fun findNearestBuilding(point: LatLng): CampusBuilding {
        var nearest = ALL.first()
        var minDist = Float.MAX_VALUE
        val results = FloatArray(1)

        for (building in ALL) {
            val target = building.centerLatLng
            Location.distanceBetween(
                point.latitude,
                point.longitude,
                target.latitude,
                target.longitude,
                results
            )
            if (results[0] < minDist) {
                minDist = results[0]
                nearest = building
            }
        }
        return nearest
    }

    fun normalizedToLatLng(normX: Double, normY: Double): LatLng {
        val dx = (normX - 0.5) * UpiicsaMapGeometry.CAMPUS_WIDTH_METERS
        val dy = (0.5 - normY) * UpiicsaMapGeometry.CAMPUS_HEIGHT_METERS
        val theta = Math.toRadians(UpiicsaMapGeometry.CAMPUS_BEARING.toDouble())

        val eastMeters = dx * cos(theta) + dy * sin(theta)
        val northMeters = -dx * sin(theta) + dy * cos(theta)

        val dLat = northMeters / 111_320.0
        val dLng = eastMeters / (111_320.0 * cos(Math.toRadians(UpiicsaMapGeometry.CAMPUS_CENTER.latitude)))

        return LatLng(
            UpiicsaMapGeometry.CAMPUS_CENTER.latitude + dLat,
            UpiicsaMapGeometry.CAMPUS_CENTER.longitude + dLng
        )
    }
}