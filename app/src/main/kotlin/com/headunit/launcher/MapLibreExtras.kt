package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.material.icons.rounded.*

/**
 * Extra layers for the MapLibre test map's style: road number badges (in the UK colours) and live traffic colours from TomTom (with the
 * user's own TomTom key, entered in Settings). Plain style rules, no Android here, so they can be checked away from a phone.
 */
object MapExtras {
    const val TRAFFIC = "traffic"
    /** The badge pictures the map is given ([MapLibreEngine] draws them): blue for motorways, green for main roads, white for the rest. */
    const val SHIELD_BLUE = "hn-shield-blue"; const val SHIELD_GREEN = "hn-shield-green"; const val SHIELD_WHITE = "hn-shield-white"

    const val ONEWAY = "oneway"
    fun onewayIcon(dark: Boolean) = if (dark) "oneway-night" else "oneway-day"

    /**
     * Arrows along one-way streets, close in only. Not on motorways and trunk roads (always one-way there), slip roads or tunnels.
     * Access roads and car park lanes get smaller ones, from closer in, as they're narrow and there are many (desko1973, #747).
     * They give way to names and icons, and never push one out.
     */
    fun onewayLayer(source: String, dark: Boolean): JSONObject = JSONObject("""{"id":"$ONEWAY","type":"symbol","source":"$source",
        "source-layer":"transportation","minzoom":15.7,
        "filter":["all",["match",["get","oneway"],[1,-1],true,false],["any",["match",["get","class"],["minor","tertiary","secondary","primary"],true,false],["all",[">=",["zoom"],17],["==",["get","class"],"service"]]],
          ["!=",["get","ramp"],1],["!=",["get","brunnel"],"tunnel"]],
        "layout":{"symbol-placement":"line","symbol-spacing":["interpolate",["linear"],["zoom"],16,90,18,150],
          "icon-image":"${onewayIcon(dark)}","icon-size":["interpolate",["linear"],["zoom"],15.7,0.55,17,["case",["==",["get","class"],"service"],0.6,0.9],18,["case",["==",["get","class"],"service"],0.75,1.15]],
          "icon-rotate":["case",["==",["get","oneway"],-1],180,0],"icon-rotation-alignment":"map","icon-pitch-alignment":"map",
          "icon-allow-overlap":false,"icon-ignore-placement":true,"icon-padding":0},"paint":{}}""")

    private fun a(vararg v: Any): JSONArray = JSONArray().apply { v.forEach { put(it) } }

    /** The names of the roads on the route: written beside the line, not on it. */
    const val ROUTE_NAMES = "road-label-route"
    /** A name no road has: the layer shows nothing. */
    const val NO_NAME = "~"
    /** The layer for them, made from the street names' own ([names]) so it keeps the theme's colours. Shows nothing until a route is set. */
    fun routeNameLayer(names: JSONObject): JSONObject {
        val l = JSONObject(names.toString()).put("id", ROUTE_NAMES).put("filter", a("==", a("get", "name"), NO_NAME))
        // (further from the middle of the road as the line gets wider close in)
        l.getJSONObject("layout").put("symbol-spacing", 400).put("text-offset", a("interpolate", a("linear"), a("zoom"), 14, a("literal", a(0, 1.35)), 17, a("literal", a(0, 1.7)), 20, a("literal", a(0, 3.2))))
        return l
    }

    /**
     * Road number badges along the roads ("M3", "A31", "B3000"), from the map tiles' road numbers: always upright and facing the
     * screen, spaced out, from zoom 10 (main roads) and 13 (the rest). UK colours: motorways blue with white numbers, trunk and primary
     * roads green with yellow numbers, others white with black.
     */
    fun shieldLayer(source: String): JSONObject {
        val cls = a("get", "class")
        val main = a("trunk", "primary")
        return JSONObject().put("id", "road-shield").put("type", "symbol").put("source", source).put("source-layer", "transportation_name")
            .put("minzoom", 10)
            .put("filter", a("all", a("has", "ref"), a("<=", a("coalesce", a("get", "ref_length"), a("length", a("to-string", a("get", "ref")))), 6),
                a("any", a("match", cls, a("motorway", "trunk", "primary"), true, false),
                    a("all", a(">=", a("zoom"), 13), a("match", cls, a("secondary", "tertiary"), true, false)))))
            .put("layout", JSONObject()
                .put("symbol-placement", "line")
                // (a road comes in many short pieces, each one getting its own badge, and a dual road in two, so there's some clear space
                // round each. It was 110 wide with none near a tile's edge, which left most roads with no number at all, desko1973 #733)
                .put("symbol-spacing", 350)
                .put("icon-padding", a("interpolate", a("linear"), a("zoom"), 10, 10, 16, 36))
                .put("text-field", a("get", "ref"))
                .put("text-font", a("Noto Sans Bold"))
                .put("text-size", a("interpolate", a("linear"), a("zoom"), 10, 10, 16, 12))
                .put("text-rotation-alignment", "viewport").put("text-pitch-alignment", "viewport")
                .put("icon-rotation-alignment", "viewport").put("icon-pitch-alignment", "viewport")
                .put("icon-image", a("match", cls, "motorway", SHIELD_BLUE, main, SHIELD_GREEN, SHIELD_WHITE))
                .put("icon-text-fit", "both").put("icon-text-fit-padding", a(2, 5, 2, 5))
                .put("text-padding", 6).put("symbol-avoid-edges", false))
            .put("paint", JSONObject().put("text-color", a("match", cls, "motorway", "#FFFFFF", main, "#FFD200", "#111111")))
    }

    /**
     * Shops and places as on the Mapbox map: the map's own little icon in a circle coloured by what the place is (food and drink amber,
     * shops blue, parks green, health red, schools tan, travel violet, things to do pink, the rest grey), its name in the same colour,
     * from zoom 15. The circle pictures are made only when the map first needs one (see [poiIcon]).
     */
    /** Settings › Places on the map: every car park, petrol station and charger shown (named or not, from further out), or only named ones. */
    @Volatile var parkingAll = false
    @Volatile var fuelAll = true
    @Volatile var evAll = true
    /** Settings › Places on the map › Shops and places. Off: only [STAY], with petrol, chargers and car parks by their own switches. */
    @Volatile var shopsAll = true
    /** Settings › Fuel & charging › Your brands › Only these: the words a petrol station's name must have one of to be on the map; empty shows them all (#880). */
    @Volatile var fuelOnly: List<String> = emptyList()
    /** Settings › 3D › Lit windows at night. */
    @Volatile var litWindows = true
    private val STAY = listOf("railway", "bus", "airport", "ferry_terminal", "harbor", "hospital", "park", "garden", "nature_reserve", "parking", "fuel")
    /** On a route: only the places that help a driver (see [QUIET_KEEP]), so bus stops, offices and small shops don't crowd the road ahead. */
    @Volatile var quiet = false
    /** Settings › Places on the map › Place icon size: "small", "normal" or "large", and on the car screen "largest" (see [poiIconSize]). */
    @Volatile var poiSize = "normal"
    // The circles' widths at the normal size, in the app's units: what a driver looks for stands out (desko1973 #806, Inaccurate21 #813).
    private const val BIG = 30.0
    private const val USUAL = 24.0
    /** Every circle's width at the small size, and before there was a choice. */
    private const val SMALL = 20.0
    private fun poiWidth(big: Boolean, size: String) = when (size) { "small" -> SMALL; "large" -> (if (big) BIG else USUAL) * 1.35; "largest" -> (if (big) BIG else USUAL) * 1.9; else -> if (big) BIG else USUAL }
    private fun byWidth(size: String, of: (Double, Double) -> Any): JSONArray = a("match", a("coalesce", a("get", "class"), "x"), a("fuel", "parking"),
        of(poiWidth(true, size), BIG), of(poiWidth(false, size), USUAL))
    /** How much the circle pictures, made at the normal size, are scaled. (A charger's class is "fuel" too.) */
    fun poiIconSize(size: String = poiSize): JSONArray = byWidth(size) { w, made -> w / made }
    /** How far under its circle a place's name starts, in letter heights. */
    fun poiNameOffset(size: String = poiSize): JSONArray = byWidth(size) { w, _ -> a("literal", a(0, Math.round((w / 2 + 1.4) / 12 * 100) / 100.0)) }
    /** The classes of place still shown on a route: somewhere to fill up, park, eat or sleep, and the well-known landmarks of a town. */
    private val QUIET_KEEP = listOf("fuel", "charging_station", "parking", "fast_food", "supermarket", "hospital", "railway", "airport", "ferry_terminal",
        "stadium", "museum", "castle", "attraction", "zoo", "theatre", "university", "lodging")
    // How close in each kind of place shows. The map's data ranks places by how common their kind is, which in a city put bus stops and
    // clinics first and supermarkets last; this is by what helps a driver. Everything not listed shows from zoom [CLOSE].
    private const val CLOSE = 18
    /** From zoom 14: groceries, stations and what a town is known for. */
    private val FROM14 = listOf("grocery", "supermarket", "ferry_terminal", "airport", "stadium", "zoo", "castle")
    /** From zoom 15, the usual view while driving about: somewhere to eat, drink, sleep or run an errand, and the sights. */
    private val FROM15 = listOf("museum", "attraction", "fast_food", "restaurant", "cafe", "bar", "beer", "pub", "bakery", "ice_cream", "lodging", "pharmacy",
        "cinema", "theatre", "convenience")
    /** From zoom 16: the other shops ([POI_KINDS]' own list) and these. */
    private val FROM16 = listOf("park", "golf", "campsite", "monument", "university", "toilets", "library", "swimming", "sports", "fitness_centre")
    /** Street clutter, never shown. */
    private val NEVER = listOf("gate", "lift_gate", "swing_gate", "sally_port", "cycle_barrier", "stile", "bollard", "bicycle_parking", "motorcycle_parking", "waste_basket", "recycling",
        "telephone", "drinking_water", "entrance", "atm", "artwork", "post_box", "map", "board", "guidepost", "tactile_map", "tactile_model", "terminal")

    /** The zoom a place shows from (car parks, petrol stations and chargers have their own: see [poiFilter]). */
    private fun fromZoom(): JSONArray {
        val cls = a("get", "class"); val sub = a("get", "subclass")
        fun one(v: JSONArray, l: List<String>) = a("in", v, a("literal", JSONArray(l)))
        return a("case",
            a("any", one(cls, FROM14), one(sub, listOf("supermarket", "mall")), a("all", a("==", cls, "railway"), a("!=", sub, "tram_stop")),
                a("all", a("==", cls, "hospital"), a("==", sub, "hospital")), a("all", a("==", cls, "attraction"), a("<", a("coalesce", a("get", "rank"), 99), 4))), 14,
            a("any", one(cls, FROM15), one(sub, FROM15 + "post_office" + "department_store")), 15,
            a("any", one(cls, FROM16), one(cls, POI_KINDS.first { it.first == "shop" }.second)), 16, CLOSE)
    }

    /** Each places layer's own filter (before [poiFilter] adds to it), for redoing it when the setting changes. */
    val poiBase = java.util.concurrent.ConcurrentHashMap<String, Any>()

    fun poiFilter(base: Any?, allParks: Boolean, allFuel: Boolean = fuelAll, allEv: Boolean = evAll, few: Boolean = quiet, shops: Boolean = shopsAll): JSONArray {
        val cls = a("get", "class")
        val park = a("==", cls, "parking")
        val fuel = a("==", a("get", "subclass"), "fuel")
        val ev = a("==", a("get", "subclass"), "charging_station")
        // (car parks only with a name, and not one that says it's private: the map's data doesn't say who may use one, and the ones with
        // no name are nearly all residents' courts and works yards, dozens to a housing estate)
        val nm = a("downcase", a("coalesce", a("get", "name"), ""))
        val shut = JSONArray().put("any").also { o -> for (w in PublicParking.PRIVATE_WORDS) o.put(a("in", w, nm)) }
        val named = a("any", a("all", a("has", "name"), a("!", a("all", park, shut))), if (allFuel) fuel else false, if (allEv) ev else false)
        val z = a("zoom")
        val when0 = a("case", park, a(">=", z, if (allParks) 15 else 16),
            fuel, a(">=", z, if (allFuel) 13 else 16), ev, a(">=", z, if (allEv) 13 else 16), a(">=", z, fromZoom()))
        val rule = a("all", named, when0)
        // (whole words: "bp" isn't in "bpost")
        if (fuelOnly.isNotEmpty()) { val wide = a("concat", " ", nm, " ")
            rule.put(JSONArray().put("any").put(a("!", fuel)).also { o -> for (w in fuelOnly) o.put(a("in", " $w ", wide)) }) }
        if (few) rule.put(a("any", a("in", cls, a("literal", JSONArray(QUIET_KEEP))), fuel, ev, a("==", a("get", "subclass"), "supermarket")))
        // ("hospital" covers clinics and the like too in the map's data: only real hospitals stay)
        if (!shops) rule.put(a("all", a("in", cls, a("literal", JSONArray(STAY))), a("any", a("!=", cls, "hospital"), a("==", a("get", "subclass"), "hospital"))))
        return if (base != null && base != JSONObject.NULL) a("all", base, rule) else rule
    }

    /** What each kind of place covers (OpenMapTiles' classes); anything else is "other". */
    internal val POI_KINDS = listOf(
        "food" to listOf("restaurant", "fast_food", "cafe", "bar", "beer", "ice_cream", "bakery", "alcohol_shop", "food_court", "pub"),
        "shop" to listOf("shop", "grocery", "clothing_store", "convenience", "supermarket", "hairdresser", "laundry", "jewelry", "florist", "furniture", "gift", "books", "shoes", "mobile_phone", "hardware", "electronics", "bag", "pet", "toys", "doityourself", "garden_centre", "optician", "stationery", "butcher", "bank", "atm", "post"),
        "park" to listOf("park", "garden", "playground", "pitch", "golf", "zoo", "campsite", "dog_park", "nature_reserve", "picnic_site"),
        "health" to listOf("hospital", "doctors", "dentist", "pharmacy", "veterinary", "clinic"),
        "edu" to listOf("school", "college", "university", "kindergarten", "library"),
        "travel" to listOf("bus", "railway", "tram_stop", "fuel", "parking", "car", "bicycle", "bicycle_rental", "ferry_terminal", "harbor", "airport", "aerialway", "charging_station", "taxi"),
        "fun" to listOf("lodging", "attraction", "museum", "theatre", "cinema", "art_gallery", "castle", "monument", "music", "stadium", "swimming", "fitness_centre", "sports"),
    )
    /** Places with a find button of their own are in that button's colour: petrol stations red, chargers green, car parks blue, food orange, groceries light green. */
    private val POI_OWN = listOf("fuel", "charging_station", "parking", "grocery", "supermarket", "tram_stop")
    private val POI_OTHER = listOf("place_of_worship", "police", "fire_station", "toilets", "town_hall", "information", "office", "cemetery", "x")
    /** The names of all of [poiIcon]'s pictures for one look, to make before the map asks. */
    fun poiIconNames(dark: Boolean): List<String> { val d = if (dark) "d" else "l"
        return POI_KINDS.flatMap { (k, l) -> l.map { "hzp|$d|$k|$it" } } + POI_OTHER.map { "hzp|$d|other|$it" } }

    /**
     * The places from zoom 13 ("poi-r1") as five layers, least important first: the map gives room to its topmost layer first, so where two
     * would overlap the one that matters more to a driver stays. (One layer sorted by importance did the same, but then MapLibre draws
     * every single label on its own: in central London, tilted, that was three quarters of all the map's work.)
     */
    fun poiLayers(l: JSONObject, dark: Boolean): List<JSONObject> = POI_STEPS.map { (id, from) ->
        JSONObject(l.toString()).put("id", id).put("minzoom", from).also { restylePoi(it, dark) } }
    private val POI_STEPS = listOf("poi-r1" to 16.0, "poi-r1-15" to 15.0, "poi-r1-park" to 15.0, "poi-r1-14" to 14.0, "poi-r1-fuel" to 13.0)

    fun restylePoi(l: JSONObject, dark: Boolean) {
        val lay = l.optJSONObject("layout") ?: return
        if (lay.opt("icon-image") == null) return
        val cls = a("get", "class")
        val cat = JSONArray().put("match").put(cls).also { m -> for ((k, l) in POI_KINDS) m.put(JSONArray(l)).put(k) }.put("other")
        // (a charger's class is "fuel" too in the map's data: only its subclass tells it from a petrol station)
        // (and a tram stop is a "railway": its own icon and colour, so it isn't taken for a station, #911)
        val kind = a("case", a("==", a("get", "subclass"), "charging_station"), "charging_station", a("==", a("get", "subclass"), "tram_stop"), "tram_stop", a("coalesce", a("get", "class"), "x"))
        lay.put("icon-image", a("concat", "hzp|" + (if (dark) "d" else "l") + "|", cat, "|", kind))
        lay.put("icon-size", poiIconSize()).put("text-anchor", "top").put("text-offset", poiNameOffset()).put("text-size", 12).put("text-font", a("Noto Sans Bold"))
        val byCat = if (dark) a("match", cat, "food", "#F2B04E", "shop", "#8DB6EA", "park", "#7CC48A", "health", "#EE8A8A", "edu", "#CFA67E", "travel", "#A9A8F0", "fun", "#E19AD6", "#B4BAC6")
            else a("match", cat, "food", "#B26A00", "shop", "#2F6DC0", "park", "#2E8A48", "health", "#C23B3B", "edu", "#8A5A2E", "travel", "#5A55C8", "fun", "#A8459A", "#5D6470")
        val col = if (dark) a("match", kind, "fuel", "#FF8A7E", "charging_station", "#6BD48A", "parking", "#86B3FF", "grocery", "#A5D06C", "supermarket", "#A5D06C", "tram_stop", "#4FC3BC", byCat)
            else a("match", kind, "fuel", "#C62F22", "charging_station", "#1E7F3C", "parking", "#2563D0", "grocery", "#4C7A1C", "supermarket", "#4C7A1C", "tram_stop", "#0B7A75", byCat)
        // (only places with a name, as Mapbox's, so unnamed spots don't crowd the map; car parks from zoom 16, and with Settings ›
        // Car parks on, every car park, named or not, from zoom 15). Two layers: what's worth showing before you're right on top of it, and
        // the rest, which is left out while the map is tilted for driving
        val own = a("any", a("==", cls, "parking"), a("==", cls, "fuel"))
        val f = a("all", a("match", a("geometry-type"), a("MultiPoint", "Point"), true, false), a("!", a("in", a("coalesce", a("get", "subclass"), ""), a("literal", JSONArray(NEVER)))),
            when (l.optString("id")) {
                "poi-r7" -> a("all", a("!", own), a("==", fromZoom(), CLOSE))
                "poi-r1-fuel" -> a("==", cls, "fuel")
                "poi-r1-park" -> a("==", cls, "parking")
                "poi-r1-14" -> a("all", a("!", own), a("==", fromZoom(), 14))
                "poi-r1-15" -> a("all", a("!", own), a("==", fromZoom(), 15))
                else -> a("all", a("!", own), a("==", fromZoom(), 16))
            })
        poiBase[l.optString("id")] = f
        // (room round each, more the further out you are, so a city centre isn't wall to wall icons)
        lay.put("icon-padding", a("interpolate", a("linear"), a("zoom"), 13, 4, 15, 16, 17, 12, 19, 3))
        l.put("filter", poiFilter(f, parkingAll, fuelAll, evAll))
        val paint = l.optJSONObject("paint") ?: JSONObject().also { l.put("paint", it) }
        paint.put("text-color", col).put("text-halo-color", if (dark) "#1C2130" else "#FFFFFF").put("text-halo-width", 1.4)
    }

    /** One of [restylePoi]'s pictures ("hzp|d or l|kind|the place's class"): a Material icon for what the place is, in a coloured circle; null if not one of ours. */
    fun poiIcon(density: Float, id: String): android.graphics.Bitmap? {
        val p = id.split('|'); if (p.size != 4 || p[0] != "hzp") return null
        val dark = p[1] == "d"
        val own = p[3] in POI_OWN
        val fill = if (own) when (p[3]) { "fuel" -> 0xFFEA4335; "charging_station" -> 0xFF34A853; "grocery", "supermarket" -> 0xFF7CB342; "tram_stop" -> if (dark) 0xFF2BA39B else 0xFF0B7A75; else -> if (dark) 0xFF4C8DFF else 0xFF2F74F0 }.toInt() else when (p[2]) {
            "food" -> 0xFFF29900; "shop" -> if (dark) 0xFF7FA9E6 else 0xFF3B7DD8; "park" -> if (dark) 0xFF6DBA7D else 0xFF3E9E58
            "health" -> if (dark) 0xFFE47A7A else 0xFFD94848; "edu" -> if (dark) 0xFFC79A70 else 0xFFA06A3A; "travel" -> if (dark) 0xFF9C9BEA else 0xFF6A64D6
            "fun" -> if (dark) 0xFFD98BCD else 0xFFB8559F; else -> if (dark) 0xFFA3A9B6 else 0xFF6F7682
        }.toInt()
        val wide = if (p[3] == "fuel" || p[3] == "charging_station" || p[3] == "parking") BIG else USUAL
        val size = Math.round(wide * density).toInt()
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp); val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val r = size / 2f
        // (a thin dark ring, so the circle stands out on any ground)
        paint.color = if (dark) 0xFF1C2130.toInt() else 0xFFFFFFFF.toInt(); c.drawCircle(r, r, r, paint)
        paint.color = fill; c.drawCircle(r, r, r - Math.max(1f, 1.2f * density), paint)
        // the icon: dark on the night map's circles, white on the day map's (as Mapbox's)
        paint.color = if (dark && !own) 0xFF1A1E2A.toInt() else 0xFFFFFFFF.toInt()
        drawVector(c, glyphFor(p[3], p[2]), r, r, (wide * 0.65).toFloat() * density, paint)
        return bmp
    }

    /** The Material icon for a place's class (OpenMapTiles' classes), or its kind's own when the class has none of its own. */
    private fun glyphFor(cls: String, cat: String): androidx.compose.ui.graphics.vector.ImageVector {
        val I = androidx.compose.material.icons.Icons.Rounded
        return when (cls) {
            "restaurant", "food_court" -> I.Restaurant
            "fast_food" -> I.Fastfood
            "cafe" -> I.LocalCafe
            "bar", "beer", "pub" -> I.SportsBar
            "alcohol_shop" -> I.LocalBar
            "ice_cream" -> I.Icecream
            "bakery" -> I.BakeryDining
            "grocery", "supermarket", "convenience", "butcher" -> I.LocalGroceryStore
            "clothing_store", "shoes" -> I.Checkroom
            "hairdresser" -> I.ContentCut
            "bank", "town_hall" -> I.AccountBalance
            "atm" -> I.LocalAtm
            "post" -> I.LocalPostOffice
            "pharmacy" -> I.LocalPharmacy
            "hospital", "clinic", "doctors" -> I.LocalHospital
            "dentist" -> I.MedicalServices
            "veterinary", "pet", "dog_park" -> I.Pets
            "park", "garden", "nature_reserve", "picnic_site", "campsite", "zoo" -> I.Park
            "playground" -> I.Toys
            "pitch", "sports", "stadium" -> I.SportsSoccer
            "golf" -> I.GolfCourse
            "swimming" -> I.Pool
            "fitness_centre" -> I.FitnessCenter
            "school", "college", "university", "kindergarten" -> I.School
            "library" -> I.LocalLibrary
            "bus" -> I.DirectionsBus
            "railway" -> I.Train
            "tram_stop" -> I.Tram
            "fuel" -> I.LocalGasStation
            "parking" -> I.LocalParking
            "charging_station" -> I.EvStation
            "bicycle", "bicycle_rental" -> I.PedalBike
            "car" -> I.DirectionsCar
            "airport" -> I.LocalAirport
            "ferry_terminal", "harbor" -> I.DirectionsBoat
            "taxi" -> I.LocalTaxi
            "lodging" -> I.Hotel
            "museum" -> I.Museum
            "theatre" -> I.TheaterComedy
            "cinema" -> I.LocalMovies
            "art_gallery" -> I.Palette
            "place_of_worship" -> I.Church
            "police" -> I.LocalPolice
            "fire_station" -> I.LocalFireDepartment
            "toilets" -> I.Wc
            "attraction", "castle", "monument", "music" -> I.Attractions
            else -> when (cat) {
                "food" -> I.Restaurant; "shop" -> I.Storefront; "park" -> I.Park; "health" -> I.LocalHospital; "edu" -> I.School
                "travel" -> I.DirectionsCar; "fun" -> I.Attractions; else -> I.Place
            }
        }
    }

    /** Draws [v]'s shapes in [paint]'s colour, [size] across, centred on ([cx], [cy]). */
    private fun drawVector(c: android.graphics.Canvas, v: androidx.compose.ui.graphics.vector.ImageVector, cx: Float, cy: Float, size: Float, paint: android.graphics.Paint) {
        val k = size / Math.max(v.viewportWidth, v.viewportHeight)
        val m = android.graphics.Matrix().apply { setScale(k, k); postTranslate(cx - v.viewportWidth * k / 2f, cy - v.viewportHeight * k / 2f) }
        fun walk(g: androidx.compose.ui.graphics.vector.VectorGroup) {
            for (node in g) when (node) {
                is androidx.compose.ui.graphics.vector.VectorPath -> {
                    val path = androidx.compose.ui.graphics.vector.PathParser().addPathNodes(node.pathData).toPath().asAndroidPath()
                    if (node.pathFillType == androidx.compose.ui.graphics.PathFillType.EvenOdd) path.fillType = android.graphics.Path.FillType.EVEN_ODD
                    path.transform(m); c.drawPath(path, paint)
                }
                is androidx.compose.ui.graphics.vector.VectorGroup -> walk(node)
            }
        }
        walk(v.root)
    }

    /** TomTom's live traffic for the map (their flow tiles, with [key]; null: no key, no traffic). */
    fun trafficSource(key: String): JSONObject =
        JSONObject().put("type", "vector").put("minzoom", 0).put("maxzoom", 22).put("tileSize", 512)
            .put("tiles", a("https://api.tomtom.com/traffic/map/4/tile/flow/relative/{z}/{x}/{y}.pbf?key=" + java.net.URLEncoder.encode(key, "UTF-8")))

    /** Horizon's own traffic for the map: the same layer, with its lines put in by the app ([HorizonTraffic.geoJson]). */
    fun horizonSource(): JSONObject = JSONObject().put("type", "geojson").put("tolerance", 0.2).put("buffer", 32)
        .put("data", JSONObject(HorizonTraffic.NONE))
    fun horizonLayer(): JSONObject = trafficLayer().apply {
        remove("source-layer")
        // (fainter where only one bus says so)
        getJSONObject("paint").put("line-opacity", a("case", a("==", a("get", "unsure"), true), 0.45, 0.85))
    }

    /** HERE's traffic ([HereTraffic]): the same layers, from lines put in by the app. */
    fun hereLayer(l: JSONObject): JSONObject = l.apply { remove("source-layer") }

    /**
     * A road's colour from how fast it's moving, as a share of its usual clear-road speed. [heavy] (Settings > Only show heavier
     * traffic): a road counts as slow, and as queuing, at lower speeds, so waiting at lights in a town isn't coloured in (#722).
     */
    fun trafficColour(heavy: Boolean): JSONArray {
        val level = a("coalesce", a("get", "traffic_level"), 1)
        return a("case", a("==", a("get", "road_closure"), true), "#8E1C1C",
            if (heavy) a("step", level, "#8E1C1C", 0.1, "#E03A32", 0.25, "#F39A1E", SLOW_HEAVY, "#2FB55A")
            else a("step", level, "#8E1C1C", 0.15, "#E03A32", 0.4, "#F39A1E", SLOW, "#2FB55A"))
    }
    private const val SLOW = 0.75
    private const val SLOW_HEAVY = 0.5

    /** Which roads are drawn with free-flowing traffic left out: the slow ones and the closed ones. */
    fun trafficShown(heavy: Boolean): String =
        a("any", a("==", a("get", "road_closure"), true), a("<", a("coalesce", a("get", "traffic_level"), 1), if (heavy) SLOW_HEAVY else SLOW)).toString()

    /**
     * The traffic colours: a line along each side of the road (on the side traffic drives, where TomTom gives each direction its own
     * line), green flowing, orange slow, red queuing, dark red stopped or closed. From zoom 9; a little see-through.
     */
    fun trafficLayer(): JSONObject {
        val oneSide = a("==", a("get", "traffic_road_coverage"), "one_side")
        val side = a("case", a("==", a("get", "left_hand_traffic"), true), -1, 1)
        fun off(px: Double) = a("case", oneSide, a("*", side, px), 0)
        return JSONObject().put("id", "traffic").put("type", "line").put("source", TRAFFIC).put("source-layer", "Traffic flow").put("minzoom", 9)
            .put("layout", JSONObject().put("line-join", "round").put("line-cap", "round"))
            .put("paint", JSONObject()
                .put("line-color", trafficColour(false))
                .put("line-width", a("interpolate", a("exponential", 1.5), a("zoom"), 9, 1.0, 13, 2.2, 16, 4.0, 19, 8.0))
                .put("line-offset", a("interpolate", a("exponential", 1.5), a("zoom"), 9, off(0.8), 13, off(2.0), 16, off(5.0), 19, off(14.0)))
                .put("line-opacity", 0.85))
    }

    /** Closed roads, over the traffic colours: red and white stripes like a barrier, so they aren't taken for a queue (#728). */
    val CLOSED = listOf("traffic-closed-base", "traffic-closed")
    fun closedLayers(): List<JSONObject> = CLOSED.map { id ->
        val base = id == CLOSED[0]
        trafficLayer().put("id", id).put("filter", a("==", a("get", "road_closure"), true)).apply {
            getJSONObject("layout").put("line-cap", if (base) "round" else "butt")
            getJSONObject("paint").put("line-color", if (base) "#FFFFFF" else "#D7263D").put("line-opacity", 1.0)
                .put("line-width", a("interpolate", a("exponential", 1.5), a("zoom"), *(if (base) arrayOf(9, 2.0, 13, 4.2, 16, 7.0, 19, 13.0) else arrayOf(9, 1.4, 13, 2.8, 16, 4.8, 19, 9.0))))
            if (!base) getJSONObject("paint").put("line-dasharray", a(1.3, 1.1))
        }
    }
}
