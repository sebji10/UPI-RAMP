package com.ipn.upiicsa.upiramp.ui.theme

import com.google.android.gms.maps.model.MapStyleOptions

object MapDarkStyle {
    private const val DARK_STYLE_JSON = """
    [
      {
        "elementType": "geometry",
        "stylers": [{ "color": "#1d2228" }]
      },
      {
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#8ec3b9" }]
      },
      {
        "elementType": "labels.text.stroke",
        "stylers": [{ "color": "#1a3646" }]
      },
      {
        "featureType": "landscape.natural",
        "elementType": "geometry",
        "stylers": [{ "color": "#18232c" }]
      },
      {
        "featureType": "poi",
        "elementType": "geometry",
        "stylers": [{ "color": "#24303c" }]
      },
      {
        "featureType": "poi",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#6f9ba5" }]
      },
      {
        "featureType": "poi.park",
        "elementType": "geometry.fill",
        "stylers": [{ "color": "#162925" }]
      },
      {
        "featureType": "road",
        "elementType": "geometry",
        "stylers": [{ "color": "#2c3947" }]
      },
      {
        "featureType": "road",
        "elementType": "geometry.stroke",
        "stylers": [{ "color": "#212a37" }]
      },
      {
        "featureType": "road",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#9ca5b3" }]
      },
      {
        "featureType": "road.highway",
        "elementType": "geometry",
        "stylers": [{ "color": "#3c4d5e" }]
      },
      {
        "featureType": "road.highway",
        "elementType": "geometry.stroke",
        "stylers": [{ "color": "#1f2835" }]
      },
      {
        "featureType": "transit",
        "elementType": "geometry",
        "stylers": [{ "color": "#2f3948" }]
      },
      {
        "featureType": "water",
        "elementType": "geometry",
        "stylers": [{ "color": "#0e1626" }]
      }
    ]
    """

    val darkMapStyleOptions: MapStyleOptions by lazy {
        MapStyleOptions(DARK_STYLE_JSON)
    }
}