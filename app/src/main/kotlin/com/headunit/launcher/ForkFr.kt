package com.headunit.launcher

import kotlin.math.abs

/*
 * Fork FR : ce qui est propre à la version française et ne dépend pas du reste du code est rangé ici, à part des fichiers de
 * l'original, pour que les fusions avec Horizon Nav ne le touchent pas (moins de conflits, moins de risque de le perdre).
 */

/**
 * Le retard du GPS, mesuré tout seul dans les virages (Réglages › En conduisant › Avance de la flèche › Auto).
 *
 * Le gyroscope du téléphone voit la voiture tourner sans délai ; le cap GPS le voit avec un retard (le point a déjà vieilli quand il
 * arrive). Dans chaque virage franc, on cherche le décalage (0 à 2,5 s) pour lequel la courbe du cap GPS colle le mieux à celle du
 * gyroscope : c'est ce retard que la flèche doit rattraper. On garde la médiane des derniers virages.
 */
object GpsLag {
    private class Fix(val t: Long, val bearing: Double)
    private val fixes = ArrayDeque<Fix>()
    private val estimates = ArrayDeque<Double>()
    private var lastTurnAt = 0L

    /** Le retard mesuré (en secondes), ou null tant qu'il n'y a pas eu assez de virages. */
    @Volatile var lag: Double? = null; private set
    /** Pour le diagnostic : nombre de virages mesurés, et le dernier retard trouvé. */
    @Volatile var turns = 0; private set
    @Volatile var lastFound = Double.NaN; private set

    fun restore(saved: Double?) { if (saved != null && saved in 0.0..2.5 && lag == null) lag = saved }

    private fun unwrap(d: Double): Double { var x = d; while (x > 180.0) x -= 360.0; while (x < -180.0) x += 360.0; return x }

    /**
     * Un point GPS avec un vrai cap (pas un cap calculé), arrivé maintenant. Renvoie le nouveau retard quand il vient de changer
     * (pour le garder dans les réglages), null sinon.
     */
    @Synchronized fun onFix(bearing: Double, speedMs: Double): Double? {
        val now = android.os.SystemClock.uptimeMillis()
        if (speedMs < 5.0 || !Gyro.alive()) { fixes.clear(); return null }
        fixes.addLast(Fix(now, bearing))
        while (fixes.isNotEmpty() && now - fixes.first().t > 9000L) fixes.removeFirst()
        if (fixes.size < 6 || now - lastTurnAt < 6000L) return null
        // un virage franc dans la fenêtre : au moins 35° de cap en tout, et le dernier point au calme (sorti du virage)
        val f = fixes.toList()
        val b0 = f.first().bearing
        val curve = DoubleArray(f.size); var acc = 0.0
        for (i in 1 until f.size) { acc += unwrap(f[i].bearing - f[i - 1].bearing); curve[i] = acc }
        val swing = curve.maxOrNull()!! - curve.minOrNull()!!
        if (swing < 35.0) return null
        if (f.size >= 3 && abs(unwrap(f[f.size - 1].bearing - f[f.size - 3].bearing)) > 8.0) return null
        // le décalage qui fait coller le gyroscope au cap GPS
        var best = Double.NaN; var bestErr = Double.MAX_VALUE
        var tau = 0.0
        while (tau <= 2.5001) {
            val ms = (tau * 1000).toLong()
            val g0 = Gyro.totalAt(f.first().t - ms)
            if (g0 != null) {
                var err = 0.0; var ok = true
                for (i in f.indices) {
                    val g = Gyro.totalAt(f[i].t - ms)
                    if (g == null) { ok = false; break }
                    val d = curve[i] - (g - g0)
                    err += d * d
                }
                if (ok) { val rms = Math.sqrt(err / f.size); if (rms < bestErr) { bestErr = rms; best = tau } }
            }
            tau += 0.1
        }
        lastTurnAt = now
        fixes.clear()
        // un virage mal suivi (gyroscope mal fixé, cap GPS bruité) : ignoré
        if (best.isNaN() || bestErr > 9.0 || b0.isNaN()) return null
        lastFound = best
        turns++
        estimates.addLast(best)
        while (estimates.size > 9) estimates.removeFirst()
        if (estimates.size < 3) return null
        val m = estimates.sorted()[estimates.size / 2]
        val old = lag
        lag = m
        return if (old == null || abs(old - m) >= 0.05) m else null
    }
}

/**
 * La météo prévue à destination pour l'heure d'arrivée (Open-Meteo, prévisions horaires), montrée dans la bulle de température
 * pendant le guidage. Null si l'heure d'arrivée est hors des prévisions ou si le service ne répond pas.
 */
object ArrivalWx {
    fun at(p: LL, whenMs: Long): Weather.Now? = try {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${p.lat}&longitude=${p.lon}" +
            "&hourly=temperature_2m,weather_code,precipitation_probability&timeformat=unixtime&forecast_days=3"
        val c = java.net.URL(url).also { Net.check() }.openConnection() as java.net.HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 10000
        val h = org.json.JSONObject(c.inputStream.bufferedReader().readText()).getJSONObject("hourly")
        val times = h.getJSONArray("time"); val temps = h.getJSONArray("temperature_2m")
        val codes = h.getJSONArray("weather_code"); val pops = h.optJSONArray("precipitation_probability")
        val target = whenMs / 1000L
        var best = -1; var bestGap = Long.MAX_VALUE
        for (i in 0 until times.length()) {
            val g = abs(times.getLong(i) - target)
            if (g < bestGap) { bestGap = g; best = i }
        }
        if (best < 0 || bestGap > 5400L) null else {
            var code = codes.getInt(best)
            // (pluie probable à 60 % ou plus alors que le code dit seulement nuageux : montrée comme pluie)
            val pop = pops?.optInt(best, 0) ?: 0
            if (code <= 3 && pop >= 60) code = 61
            Weather.Now(temps.getDouble(best), code)
        }
    } catch (e: Exception) { null }
}

/**
 * La consommation d'une voiture électrique selon le temps et la vitesse : le froid (chauffage, batterie froide : +1,3 % par degré
 * sous 15 °C, jusqu'à -20 °C), la clim (+1 % par degré au-dessus de 28 °C), et l'air qui freine au-dessus de 80 km/h de moyenne
 * (+0,8 % par km/h, jusqu'à 135) ; en ville (moins de 45 km/h de moyenne) un peu moins (-5 %). Un multiplicateur de la
 * consommation réglée, entre 0,9 et 1,8.
 */
object EvCons {
    fun factor(tempC: Double?, avgKmh: Double?): Double {
        val ft = when {
            tempC == null -> 1.0
            tempC < 15.0 -> 1.0 + (15.0 - tempC.coerceAtLeast(-20.0)) * 0.013
            tempC > 28.0 -> 1.0 + (tempC.coerceAtMost(42.0) - 28.0) * 0.01
            else -> 1.0
        }
        val fv = when {
            avgKmh == null -> 1.0
            avgKmh > 80.0 -> 1.0 + (avgKmh.coerceAtMost(135.0) - 80.0) * 0.008
            avgKmh < 45.0 -> 0.95
            else -> 1.0
        }
        return (ft * fv).coerceIn(0.9, 1.8)
    }
}

/**
 * Fork FR : les signalements Waze (police, accidents) par l'API OpenWeb Ninja (clé de l'utilisateur, offre gratuite :
 * 100 requêtes par mois). Pour tenir le quota : une requête seulement en roulant, pour toute la zone devant vous (les 50 km
 * suivants de l'itinéraire, ou environ 30 × 30 km sans itinéraire), puis de nouveau après 45 min ou 40 km ; au plus 95 par
 * mois et une part équitable par jour (jamais plus de 4). Les signalements s'ajoutent aux vôtres sur la carte et sont annoncés
 * de la même façon.
 */
object WazeFr {
    const val KEY = "waze_key"
    private const val MONTH = "waze_month"
    private const val USED = "waze_used"
    private const val DAY = "waze_day"
    private const val DAY_USED = "waze_day_used"
    private const val MONTH_CAP = 95
    private const val DAY_MAX = 4

    class Alert(val id: String, val kind: String, val pos: LL, val t: Long)

    @Volatile var alerts: List<Alert> = emptyList(); private set
    @Volatile var status = ""; private set
    private val hidden = java.util.Collections.synchronizedSet(HashSet<String>())
    @Volatile private var busy = false
    private var lastAt = 0L
    private var lastPos: LL? = null

    private fun monthNow(): String = java.text.SimpleDateFormat("yyyyMM", java.util.Locale.US).format(java.util.Date())
    private fun dayNow(): String = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

    /** Requêtes utilisées ce mois-ci. */
    fun used(prefs: Prefs): Int = if (prefs.s(MONTH, "") == monthNow()) prefs.i(USED, 0) else 0

    /** Combien de requêtes sont encore permises aujourd'hui (le reste du mois réparti sur les jours qui restent). */
    fun allowedToday(prefs: Prefs): Int {
        val left = MONTH_CAP - used(prefs)
        if (left <= 0) return 0
        val cal = java.util.Calendar.getInstance()
        val daysLeft = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH) - cal.get(java.util.Calendar.DAY_OF_MONTH) + 1
        val share = minOf(DAY_MAX, maxOf(1, Math.round(left.toDouble() / daysLeft).toInt()))
        val today = if (prefs.s(DAY, "") == dayNow()) prefs.i(DAY_USED, 0) else 0
        return (share - today).coerceAtLeast(0)
    }

    /** Les signalements encore valables (2 h pour la police, 3 h pour un accident), sauf ceux que vous avez retirés. */
    fun active(now: Long = System.currentTimeMillis()): List<Alert> =
        alerts.filter { it.id !in hidden && now - it.t < (if (it.kind == "police") 2 else 3) * 3_600_000L }

    fun hide(id: String) { hidden += id }

    /**
     * À chaque position. [ahead] : les points de l'itinéraire devant vous (vide sans itinéraire). Renvoie true quand une
     * réponse vient d'arriver (la carte est alors redessinée).
     */
    fun tick(prefs: Prefs, pos: LL, speedMs: Double, ahead: List<LL>, onDone: () -> Unit) {
        val key = prefs.s(KEY, "").trim()
        if (key.isEmpty() || busy || speedMs < 8.0 || Net.offline) return
        val now = System.currentTimeMillis()
        val moved = lastPos?.let { Geo.dist(it, pos) } ?: Double.MAX_VALUE
        if (lastAt != 0L && now - lastAt < 45 * 60_000L && moved < 40_000.0) return
        if (lastAt != 0L && now - lastAt < 10 * 60_000L) return
        if (allowedToday(prefs) <= 0) { if (!status.startsWith("Quota")) status = "Quota du jour ou du mois atteint (${used(prefs)}/100 ce mois-ci)"; return }
        lastAt = now; lastPos = pos
        val pts = if (ahead.size >= 2) ahead else listOf(LL(pos.lat - 0.14, pos.lon - 0.19), LL(pos.lat + 0.14, pos.lon + 0.19))
        val s = pts.minOf { it.lat } - 0.02; val n = pts.maxOf { it.lat } + 0.02
        val w = pts.minOf { it.lon } - 0.03; val e = pts.maxOf { it.lon } + 0.03
        busy = true
        Thread {
            try {
                // compté avant l'envoi : une requête partie compte dans le quota même si la réponse se perd
                val m = monthNow(); val d = dayNow()
                prefs.put(USED, (if (prefs.s(MONTH, "") == m) prefs.i(USED, 0) else 0) + 1); prefs.put(MONTH, m)
                prefs.put(DAY_USED, (if (prefs.s(DAY, "") == d) prefs.i(DAY_USED, 0) else 0) + 1); prefs.put(DAY, d)
                val f = { v: Double -> String.format(java.util.Locale.US, "%.5f", v) }
                val url = "https://api.openwebninja.com/waze/alerts-and-jams?bottom_left=${f(s)},${f(w)}&top_right=${f(n)},${f(e)}" +
                    "&max_alerts=200&max_jams=0&alert_types=POLICE,ACCIDENT"
                Net.check()
                val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 15000; c.readTimeout = 25000
                c.setRequestProperty("x-api-key", key)
                val code = c.responseCode
                if (code != 200) {
                    status = when (code) { 401, 403 -> "Clé refusée (erreur $code)"; 429 -> "Quota dépassé chez OpenWeb Ninja (erreur 429)"; else -> "Erreur $code" }
                } else {
                    val arr = org.json.JSONObject(c.inputStream.bufferedReader().readText()).optJSONObject("data")?.optJSONArray("alerts")
                    val out = ArrayList<Alert>()
                    val iso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                    if (arr != null) for (i in 0 until arr.length()) {
                        val a = arr.optJSONObject(i) ?: continue
                        val la = a.optDouble("latitude", Double.NaN); val lo = a.optDouble("longitude", Double.NaN)
                        if (la.isNaN() || lo.isNaN()) continue
                        val kind = if (a.optString("type") == "POLICE") "police" else "accident"
                        val t = try { iso.parse(a.optString("publish_datetime_utc").take(19))?.time } catch (e: Exception) { null } ?: System.currentTimeMillis()
                        out += Alert(a.optString("alert_id").ifBlank { "$la,$lo,$t" }, kind, LL(la, lo), t)
                    }
                    // les anciens d'ailleurs sont gardés s'ils sont encore valables (le trajet du retour, par exemple)
                    val ids = out.map { it.id }.toHashSet()
                    alerts = (out + alerts.filter { it.id !in ids }).filter { System.currentTimeMillis() - it.t < 3 * 3_600_000L }.take(400)
                    status = "${out.count { it.kind == "police" }} police, ${out.count { it.kind == "accident" }} accidents · ${used(prefs)}/100 requêtes ce mois-ci"
                }
            } catch (e: Exception) {
                status = "Échec : ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
                try { onDone() } catch (e: Exception) { }
            }
        }.start()
    }
}

/** Fork FR : les réglages propres à la version française (Mapbox en option). Les clés d'avant la fusion sont gardées. */
object ForkKeys {
    const val MAPBOX_TOKEN = "mbtoken"
    /** "osm" (OpenStreetMap 3D, par défaut) ou "mapbox". */
    const val MAP_SOURCE = "fr_mapsrc"
    /** "navigation" ou "streets". */
    const val MAPBOX_LOOK = "fr_mblook"
    /** "auto", "tomtom" ou "mapbox". */
    const val ROUTES_WITH = "dataprov"
}
