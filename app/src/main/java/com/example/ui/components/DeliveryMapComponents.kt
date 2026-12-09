package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TerracottaPrimary
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

const val WUDU_CAFE_LAT = 9.005401
const val WUDU_CAFE_LNG = 38.763611

// Bounding box centered over Addis Ababa for interactive canvas coordinate projection
private const val MAP_MIN_LAT = 8.950
private const val MAP_MAX_LAT = 9.060
private const val MAP_MIN_LNG = 38.705
private const val MAP_MAX_LNG = 38.845

val DEFAULT_SUBCITY_COORDS: Map<String, Pair<Double, Double>> = mapOf(
    "bole" to (8.9974 to 38.7867),
    "kazanchis" to (9.0168 to 38.7695),
    "megenagna" to (9.0195 to 38.8015),
    "piassa" to (9.0331 to 38.7501),
    "sarbet" to (8.9956 to 38.7389),
    "cmc" to (9.0242 to 38.8310),
    "old airport" to (8.9922 to 38.7265),
    "ayat" to (9.0180 to 38.8400)
)

fun guessSubCityCoords(subCity: String): Pair<Double, Double> {
    val clean = subCity.trim().lowercase(Locale.US)
    DEFAULT_SUBCITY_COORDS.entries.firstOrNull { (k, _) -> clean.contains(k) }?.let { return it.value }
    return 8.9990 to 38.7800
}

fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    if (lat1 == 0.0 || lng1 == 0.0 || lat2 == 0.0 || lng2 == 0.0) return 0.0
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

fun formatDistanceEta(km: Double): String {
    if (km <= 0.0) return "Addis Ababa"
    val etaMin = ((km / 22.0) * 60.0 + 6.0).toInt().coerceIn(5, 65)
    return String.format(Locale.US, "%.1f km • ~%d min", km, etaMin)
}

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
fun fetchCurrentDeviceLocation(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onError: (String) -> Unit
) {
    if (!hasLocationPermission(context)) {
        onError("Location permission is required to read your GPS coordinates.")
        return
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    val tokenSource = CancellationTokenSource()
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
        .addOnSuccessListener { location ->
            if (location != null) {
                onSuccess(location.latitude, location.longitude)
            } else {
                client.lastLocation
                    .addOnSuccessListener { last ->
                        if (last != null) {
                            onSuccess(last.latitude, last.longitude)
                        } else {
                            onError("GPS fix unavailable right now. Tap the map to pin your spot.")
                        }
                    }
                    .addOnFailureListener { e ->
                        onError(e.localizedMessage ?: "Could not retrieve GPS location.")
                    }
            }
        }
        .addOnFailureListener { e ->
            onError(e.localizedMessage ?: "GPS lookup failed. Tap map to pin manually.")
        }
}

fun openGoogleMapsPin(context: Context, lat: Double, lng: Double, label: String) {
    val uri = if (lat != 0.0 && lng != 0.0) {
        Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
    } else {
        Uri.parse("geo:0,0?q=${Uri.encode("$label, Addis Ababa")}")
    }
    val geoIntent = Intent(Intent.ACTION_VIEW, uri)
    runCatching { context.startActivity(geoIntent) }.onFailure {
        val webUri = if (lat != 0.0 && lng != 0.0) {
            Uri.parse("https://maps.google.com/?q=$lat,$lng")
        } else {
            Uri.parse("https://maps.google.com/?q=${Uri.encode("$label, Addis Ababa")}")
        }
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
    }
}

fun openGoogleMapsDirections(
    context: Context,
    destLat: Double,
    destLng: Double,
    fallbackAddress: String
) {
    val webDirectionsUrl = if (destLat != 0.0 && destLng != 0.0) {
        "https://www.google.com/maps/dir/?api=1&destination=$destLat,$destLng&travelmode=driving"
    } else {
        "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode("$fallbackAddress, Addis Ababa")}&travelmode=driving"
    }
    val navIntent = if (destLat != 0.0 && destLng != 0.0) {
        Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$destLat,$destLng"))
    } else {
        Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode("$fallbackAddress, Addis Ababa")}"))
    }
    runCatching { context.startActivity(navIntent) }.onFailure {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webDirectionsUrl))) }
    }
}

@Composable
fun InteractiveDeliveryMapCard(
    deliveryLat: Double,
    deliveryLng: Double,
    riderLat: Double = 0.0,
    riderLng: Double = 0.0,
    cafeLat: Double = WUDU_CAFE_LAT,
    cafeLng: Double = WUDU_CAFE_LNG,
    destinationLabel: String = "Delivery Pin",
    locationVerifiedForRider: Boolean = false,
    editable: Boolean = false,
    onLocationPicked: ((Double, Double) -> Unit)? = null,
    onRequestGps: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasValidDest = deliveryLat != 0.0 && deliveryLng != 0.0
    val hasLiveRider = riderLat != 0.0 && riderLng != 0.0
    val activeOriginLat = if (hasLiveRider) riderLat else cafeLat
    val activeOriginLng = if (hasLiveRider) riderLng else cafeLng
    val distKm = if (hasValidDest) haversineDistanceKm(activeOriginLat, activeOriginLng, deliveryLat, deliveryLng) else 0.0

    val surfaceBg = Color(0xFFF6EFE7)
    val roadColor = Color(0xFFE3D5C5)
    val majorRoadColor = Color(0xFFD2BEA8)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = TerracottaPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (editable) "Tap Map or Use GPS Pin" else if (hasLiveRider) "Live Rider Tracking Map" else "Delivery Map Pin",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (hasValidDest) {
                    Surface(
                        color = if (hasLiveRider) RiderTeal.copy(alpha = 0.14f) else TerracottaPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = formatDistanceEta(distKm),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasLiveRider) RiderTeal else TerracottaPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(surfaceBg)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(editable, onLocationPicked) {
                            if (editable && onLocationPicked != null) {
                                detectTapGestures { tap ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val lngRatio = (tap.x / w).toDouble().coerceIn(0.02, 0.98)
                                    val latRatio = (1.0 - (tap.y / h)).coerceIn(0.02, 0.98)
                                    val pickedLat = MAP_MIN_LAT + latRatio * (MAP_MAX_LAT - MAP_MIN_LAT)
                                    val pickedLng = MAP_MIN_LNG + lngRatio * (MAP_MAX_LNG - MAP_MIN_LNG)
                                    onLocationPicked(pickedLat, pickedLng)
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height

                    fun toPoint(lat: Double, lng: Double): Offset {
                        val xRatio = ((lng - MAP_MIN_LNG) / (MAP_MAX_LNG - MAP_MIN_LNG)).toFloat().coerceIn(0.04f, 0.96f)
                        val yRatio = (1.0 - ((lat - MAP_MIN_LAT) / (MAP_MAX_LAT - MAP_MIN_LAT))).toFloat().coerceIn(0.06f, 0.94f)
                        return Offset(xRatio * w, yRatio * h)
                    }

                    // Street grid lines
                    for (i in 1..6) {
                        val y = h * i / 7f
                        drawLine(roadColor, Offset(0f, y), Offset(w, y), strokeWidth = 2f)
                    }
                    for (j in 1..8) {
                        val x = w * j / 9f
                        drawLine(roadColor, Offset(x, 0f), Offset(x, h), strokeWidth = 2f)
                    }
                    // Bole / Ring road arteries
                    drawLine(majorRoadColor, Offset(w * 0.1f, h * 0.25f), Offset(w * 0.9f, h * 0.72f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(majorRoadColor, Offset(w * 0.42f, 0f), Offset(w * 0.56f, h), strokeWidth = 5f, cap = StrokeCap.Round)

                    val cafePt = toPoint(cafeLat, cafeLng)
                    val destPt = if (hasValidDest) toPoint(deliveryLat, deliveryLng) else null
                    val riderPt = if (hasLiveRider) toPoint(riderLat, riderLng) else null

                    // Route line
                    if (destPt != null) {
                        drawLine(
                            color = TerracottaPrimary.copy(alpha = 0.45f),
                            start = cafePt,
                            end = destPt,
                            strokeWidth = 4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    }
                    if (riderPt != null && destPt != null) {
                        drawLine(
                            color = RiderTeal,
                            start = riderPt,
                            end = destPt,
                            strokeWidth = 5.5f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Cafe HQ marker
                    drawCircle(SaffronGold.copy(alpha = 0.28f), radius = 18f, center = cafePt)
                    drawCircle(Color.White, radius = 10f, center = cafePt)
                    drawCircle(SaffronGold, radius = 7.5f, center = cafePt)

                    // Delivery pin
                    if (destPt != null) {
                        drawCircle(TerracottaPrimary.copy(alpha = 0.22f), radius = 20f, center = destPt)
                        drawCircle(Color.White, radius = 11f, center = destPt)
                        drawCircle(TerracottaPrimary, radius = 8f, center = destPt)
                    }

                    // Live Rider pin
                    if (riderPt != null) {
                        drawCircle(RiderTeal.copy(alpha = 0.25f), radius = 20f, center = riderPt)
                        drawCircle(Color.White, radius = 11f, center = riderPt)
                        drawCircle(RiderTeal, radius = 8f, center = riderPt)
                    }
                }

                // Legend overlay
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = buildString {
                            append("● Cafe")
                            if (hasValidDest) append("  ● Dest")
                            if (hasLiveRider) append("  ● Rider Live")
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (locationVerifiedForRider) {
                    Surface(
                        color = AdminIndigo.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Shared to Rider ✓",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (hasValidDest) {
                Text(
                    text = String.format(Locale.US, "Pin: %.5f, %.5f", deliveryLat, deliveryLng) +
                        if (hasLiveRider) String.format(Locale.US, " • Rider GPS: %.5f, %.5f", riderLat, riderLng) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onRequestGps != null) {
                    OutlinedButton(
                        onClick = onRequestGps,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Use My GPS", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (editable || !hasLiveRider) {
                            openGoogleMapsPin(
                                context = context,
                                lat = if (hasValidDest) deliveryLat else cafeLat,
                                lng = if (hasValidDest) deliveryLng else cafeLng,
                                label = destinationLabel
                            )
                        } else {
                            openGoogleMapsDirections(
                                context = context,
                                destLat = deliveryLat,
                                destLng = deliveryLng,
                                fallbackAddress = destinationLabel
                            )
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open Google Maps", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
