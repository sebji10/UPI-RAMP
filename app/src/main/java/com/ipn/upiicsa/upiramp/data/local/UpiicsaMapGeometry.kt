package com.ipn.upiicsa.upiramp.data.local

import com.google.android.gms.maps.model.LatLng
import kotlin.math.cos
import kotlin.math.sin

enum class RampOrientation {
    HORIZONTAL,
    VERTICAL
}

object UpiicsaMapGeometry {

    // Centro compensado 7 m al oeste-noroeste para anclar Resina, Canela y Av. Té
    val CAMPUS_CENTER = LatLng(19.39551, -99.09224)

    // Ancho ajustado (-14 m en el extremo derecho) para dejar visibles Sur 187 y C. Vainilla
    const val CAMPUS_WIDTH_METERS = 628f
    const val CAMPUS_HEIGHT_METERS = 333f
    const val CAMPUS_BEARING = 9.5f

    fun normalizedToLatLng(normX: Double, normY: Double): LatLng {
        val xImgMeters = (normX - 0.5) * CAMPUS_WIDTH_METERS
        val yImgMeters = (0.5 - normY) * CAMPUS_HEIGHT_METERS

        val theta = Math.toRadians(CAMPUS_BEARING.toDouble())
        val xEastMeters = xImgMeters * cos(theta) + yImgMeters * sin(theta)
        val yNorthMeters = -xImgMeters * sin(theta) + yImgMeters * cos(theta)

        val latRad = Math.toRadians(CAMPUS_CENTER.latitude)
        val deltaLat = yNorthMeters / 111_320.0
        val deltaLng = xEastMeters / (111_320.0 * cos(latRad))

        return LatLng(
            CAMPUS_CENTER.latitude + deltaLat,
            CAMPUS_CENTER.longitude + deltaLng
        )
    }

    fun straightSegment(
        normX: Double,
        normY: Double,
        orientation: RampOrientation,
        lengthMeters: Double = 8.5
    ): Pair<LatLng, LatLng> {
        val halfDx = if (orientation == RampOrientation.HORIZONTAL) {
            (lengthMeters / 2.0) / CAMPUS_WIDTH_METERS
        } else 0.0

        val halfDy = if (orientation == RampOrientation.VERTICAL) {
            (lengthMeters / 2.0) / CAMPUS_HEIGHT_METERS
        } else 0.0

        val start = normalizedToLatLng(normX - halfDx, normY - halfDy)
        val end = normalizedToLatLng(normX + halfDx, normY + halfDy)
        return start to end
    }
}