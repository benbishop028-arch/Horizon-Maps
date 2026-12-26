package com.headunit.launcher

import java.net.HttpURLConnection
import java.net.URL

/**
 * The areas an offline pack can be downloaded for. Each pack is built (once, on GitHub) from the matching Geofabrik extract of
 * OpenStreetMap and published as a release called "pack-<id>". Only the old Great Britain pack keeps its original release.
 *
 * The id comes from the Geofabrik path with the continent dropped: europe/france → "france", north-america/us/georgia → "us-georgia".
 * The "Build country packs" workflow uses exactly the same rule, so the app always knows where a pack will be.
 */
data class PackRegion(val id: String, val name: String, val group: String, val path: String, val country: String,
                      /** For a region inside a country (Bavaria in Germany): the country's pack id. Blank for a whole area. */
                      val parent: String = "",
                      /** Other names it goes by (Bayern for Bavaria), for working out which region you're in. */
                      val also: List<String> = emptyList(),
                      /** Other countries and islands it covers (Curaçao in Central America), by their two letters. */
                      val covers: List<String> = emptyList()) {
    // the old Great Britain pack lives in the HeadUnitOrbis repo and isn't rebuilt; every other area is built in the Horizon-Maps repo
    val url: String get() = if (id == "gb") "$RELEASES/pack-$id" else "$COUNTRY_RELEASES/pack-$id"
    /** Where the speed limit and camera files are: the same release, except the old Great Britain pack, whose extras are built in Horizon-Maps. */
    val extrasUrl: String get() = "$COUNTRY_RELEASES/pack-$id"
}

const val RELEASES = "https://github.com/benbishop028-arch/HeadUnitOrbis/releases/download"
const val COUNTRY_RELEASES = "https://github.com/benbishop028-arch/Horizon-Maps/releases/download"

object PackRegions {
    fun idOf(path: String): String {
        val parts = path.trim().trim('/').split('/')
        return (if (parts.size > 1) parts.drop(1) else parts).joinToString("-")
    }

    private fun r(group: String, path: String, name: String, cc: String) = idOf(path).let { id ->
        PackRegion(id, name, group, path, cc, also = ALSO[id] ?: emptyList(), covers = INSIDE[id]?.split(' ') ?: emptyList()) }

    /** Countries and islands that have no download of their own, by the area that has them (checked against the areas' own files). */
    private val INSIDE = mapOf(
        "dutch-caribbean" to "AW CW BQ SX MF BL",
        "central-america" to "CW AW BQ SX MF BL AI AG BB VG VI KY DM GD MS KN LC VC TT TC", "haiti-and-domrep" to "HT",
        "gcc-states" to "SA QA KW BH OM", "israel-and-palestine" to "PS", "malaysia-singapore-brunei" to "SG BN", "senegal-and-gambia" to "GM",
        "morocco" to "EH", "american-oceania" to "AS MP", "guernsey-jersey" to "JE", "italy" to "SM VA", "finland" to "AX", "china" to "HK MO")
    /** Islands and groups of islands that aren't countries of their own, the same way. */
    private val ALSO = mapOf("dutch-caribbean" to listOf("Caribbean", "Netherlands Antilles", "Bonaire", "Saba", "Sint Eustatius", "Statia", "Saint Martin"),
        "central-america" to listOf("Caribbean", "West Indies", "Antilles", "Bonaire", "Saba", "Sint Eustatius", "Saint Martin", "Tobago", "Barbuda", "Nevis", "Grenadines"))

    val groups = listOf("UK & Ireland", "Europe", "United States", "Canada", "Mexico & Central America", "South America", "Asia", "Africa", "Oceania")

    val all: List<PackRegion> = buildList {
        // the original UK packs (built by the "Build offline region pack" workflow)
        add(PackRegion("ew", "England & Wales", "UK & Ireland", "europe/great-britain", "GB"))
        // the rest of the UK is built like every other area (in Horizon-Maps), straight from Geofabrik's UK extracts
        add(r("UK & Ireland", "europe/great-britain", "Great Britain (England, Scotland & Wales)", "GB"))
        add(r("UK & Ireland", "europe/united-kingdom/england", "England", "GB"))
        add(r("UK & Ireland", "europe/united-kingdom/scotland", "Scotland", "GB"))
        add(r("UK & Ireland", "europe/united-kingdom/wales", "Wales", "GB"))
        add(r("UK & Ireland", "europe/ireland-and-northern-ireland", "Ireland & Northern Ireland", "IE"))
        add(r("UK & Ireland", "europe/isle-of-man", "Isle of Man", "IM"))
        add(r("UK & Ireland", "europe/guernsey-jersey", "Guernsey & Jersey", "GG"))
        val eu = listOf(
            "albania" to ("Albania" to "AL"), "andorra" to ("Andorra" to "AD"), "austria" to ("Austria" to "AT"), "belarus" to ("Belarus" to "BY"),
            "belgium" to ("Belgium" to "BE"), "bosnia-herzegovina" to ("Bosnia & Herzegovina" to "BA"), "bulgaria" to ("Bulgaria" to "BG"),
            "croatia" to ("Croatia" to "HR"), "cyprus" to ("Cyprus" to "CY"), "czech-republic" to ("Czechia" to "CZ"), "denmark" to ("Denmark" to "DK"),
            "estonia" to ("Estonia" to "EE"), "faroe-islands" to ("Faroe Islands" to "FO"), "finland" to ("Finland" to "FI"), "france" to ("France" to "FR"),
            "georgia" to ("Georgia" to "GE"), "germany" to ("Germany" to "DE"), "greece" to ("Greece" to "GR"), "hungary" to ("Hungary" to "HU"),
            "iceland" to ("Iceland" to "IS"), "italy" to ("Italy" to "IT"), "kosovo" to ("Kosovo" to "XK"), "latvia" to ("Latvia" to "LV"),
            "liechtenstein" to ("Liechtenstein" to "LI"), "lithuania" to ("Lithuania" to "LT"), "luxembourg" to ("Luxembourg" to "LU"),
            "macedonia" to ("North Macedonia" to "MK"), "malta" to ("Malta" to "MT"), "moldova" to ("Moldova" to "MD"), "monaco" to ("Monaco" to "MC"),
            "montenegro" to ("Montenegro" to "ME"), "netherlands" to ("Netherlands" to "NL"), "norway" to ("Norway" to "NO"), "poland" to ("Poland" to "PL"),
            "portugal" to ("Portugal" to "PT"), "romania" to ("Romania" to "RO"), "serbia" to ("Serbia" to "RS"), "slovakia" to ("Slovakia" to "SK"),
            "slovenia" to ("Slovenia" to "SI"), "spain" to ("Spain" to "ES"), "sweden" to ("Sweden" to "SE"), "switzerland" to ("Switzerland" to "CH"),
            "turkey" to ("Turkey" to "TR"), "ukraine" to ("Ukraine" to "UA"),
        )
        for ((p, nc) in eu) add(r("Europe", "europe/$p", nc.first, nc.second))
        add(r("Europe", "europe/azores", "Azores", "PT"))
        add(r("Europe", "russia", "Russia", "RU"))
        val states = listOf(
            "alabama", "alaska", "arizona", "arkansas", "california", "colorado", "connecticut", "delaware", "district-of-columbia", "florida",
            "georgia", "hawaii", "idaho", "illinois", "indiana", "iowa", "kansas", "kentucky", "louisiana", "maine", "maryland", "massachusetts",
            "michigan", "minnesota", "mississippi", "missouri", "montana", "nebraska", "nevada", "new-hampshire", "new-jersey", "new-mexico",
            "new-york", "north-carolina", "north-dakota", "ohio", "oklahoma", "oregon", "pennsylvania", "puerto-rico", "rhode-island",
            "south-carolina", "south-dakota", "tennessee", "texas", "utah", "vermont", "virginia", "washington", "west-virginia", "wisconsin", "wyoming",
        )
        for (s in states) add(r("United States", "north-america/us/$s", title(s), "US"))
        val provinces = listOf(
            "alberta", "british-columbia", "manitoba", "new-brunswick", "newfoundland-and-labrador", "northwest-territories", "nova-scotia",
            "nunavut", "ontario", "prince-edward-island", "quebec", "saskatchewan", "yukon",
        )
        for (s in provinces) add(r("Canada", "north-america/canada/$s", title(s), "CA"))
        add(r("Mexico & Central America", "north-america/mexico", "Mexico", "MX"))
        add(r("Mexico & Central America", "cut/dutch-caribbean", "Dutch Caribbean (Aruba, Bonaire, Curaçao…)", ""))
        add(r("Mexico & Central America", "central-america", "Central America (all)", ""))
        val ca = listOf(
            "bahamas" to ("Bahamas" to "BS"), "belize" to ("Belize" to "BZ"), "costa-rica" to ("Costa Rica" to "CR"), "cuba" to ("Cuba" to "CU"),
            "el-salvador" to ("El Salvador" to "SV"), "guatemala" to ("Guatemala" to "GT"), "haiti-and-domrep" to ("Haiti & Dominican Republic" to "DO"),
            "honduras" to ("Honduras" to "HN"), "jamaica" to ("Jamaica" to "JM"), "nicaragua" to ("Nicaragua" to "NI"), "panama" to ("Panama" to "PA"),
        )
        for ((p, nc) in ca) add(r("Mexico & Central America", "central-america/$p", nc.first, nc.second))
        val sa = listOf(
            "argentina" to ("Argentina" to "AR"), "bolivia" to ("Bolivia" to "BO"), "brazil" to ("Brazil" to "BR"), "chile" to ("Chile" to "CL"),
            "colombia" to ("Colombia" to "CO"), "ecuador" to ("Ecuador" to "EC"), "paraguay" to ("Paraguay" to "PY"), "peru" to ("Peru" to "PE"),
            "suriname" to ("Suriname" to "SR"), "guyana" to ("Guyana" to "GY"), "uruguay" to ("Uruguay" to "UY"), "venezuela" to ("Venezuela" to "VE"),
        )
        for ((p, nc) in sa) add(r("South America", "south-america/$p", nc.first, nc.second))
        val asia = listOf(
            "afghanistan" to ("Afghanistan" to "AF"), "armenia" to ("Armenia" to "AM"), "azerbaijan" to ("Azerbaijan" to "AZ"), "bangladesh" to ("Bangladesh" to "BD"),
            "bhutan" to ("Bhutan" to "BT"), "cambodia" to ("Cambodia" to "KH"), "china" to ("China" to "CN"), "east-timor" to ("East Timor" to "TL"),
            "gcc-states" to ("Gulf States (UAE, Saudi Arabia, Qatar…)" to "AE"), "india" to ("India" to "IN"), "indonesia" to ("Indonesia" to "ID"),
            "iran" to ("Iran" to "IR"), "iraq" to ("Iraq" to "IQ"), "israel-and-palestine" to ("Israel & Palestine" to "IL"), "japan" to ("Japan" to "JP"),
            "jordan" to ("Jordan" to "JO"), "kazakhstan" to ("Kazakhstan" to "KZ"), "kyrgyzstan" to ("Kyrgyzstan" to "KG"), "laos" to ("Laos" to "LA"),
            "lebanon" to ("Lebanon" to "LB"), "malaysia-singapore-brunei" to ("Malaysia, Singapore & Brunei" to "MY"), "maldives" to ("Maldives" to "MV"),
            "mongolia" to ("Mongolia" to "MN"), "myanmar" to ("Myanmar" to "MM"), "nepal" to ("Nepal" to "NP"), "north-korea" to ("North Korea" to "KP"),
            "pakistan" to ("Pakistan" to "PK"), "philippines" to ("Philippines" to "PH"), "south-korea" to ("South Korea" to "KR"), "sri-lanka" to ("Sri Lanka" to "LK"),
            "syria" to ("Syria" to "SY"), "taiwan" to ("Taiwan" to "TW"), "tajikistan" to ("Tajikistan" to "TJ"), "thailand" to ("Thailand" to "TH"),
            "turkmenistan" to ("Turkmenistan" to "TM"), "uzbekistan" to ("Uzbekistan" to "UZ"), "vietnam" to ("Vietnam" to "VN"), "yemen" to ("Yemen" to "YE"),
        )
        for ((p, nc) in asia) add(r("Asia", "asia/$p", nc.first, nc.second))
        // smaller areas cut out of a bigger one (Geofabrik has none of their own): the pack workflow knows them as cut/<name>
        add(r("Asia", "cut/singapore", "Singapore", "SG"))
        add(r("Asia", "cut/brunei", "Brunei", "BN"))
        val africa = listOf(
            "algeria" to ("Algeria" to "DZ"), "angola" to ("Angola" to "AO"), "benin" to ("Benin" to "BJ"), "botswana" to ("Botswana" to "BW"),
            "burkina-faso" to ("Burkina Faso" to "BF"), "burundi" to ("Burundi" to "BI"), "cameroon" to ("Cameroon" to "CM"), "canary-islands" to ("Canary Islands" to "ES"),
            "cape-verde" to ("Cape Verde" to "CV"), "central-african-republic" to ("Central African Republic" to "CF"), "chad" to ("Chad" to "TD"),
            "comores" to ("Comoros" to "KM"), "congo-brazzaville" to ("Congo (Brazzaville)" to "CG"), "congo-democratic-republic" to ("Congo (Kinshasa)" to "CD"),
            "djibouti" to ("Djibouti" to "DJ"), "egypt" to ("Egypt" to "EG"), "equatorial-guinea" to ("Equatorial Guinea" to "GQ"), "eritrea" to ("Eritrea" to "ER"),
            "ethiopia" to ("Ethiopia" to "ET"), "gabon" to ("Gabon" to "GA"), "ghana" to ("Ghana" to "GH"), "guinea" to ("Guinea" to "GN"),
            "guinea-bissau" to ("Guinea-Bissau" to "GW"), "ivory-coast" to ("Ivory Coast" to "CI"), "kenya" to ("Kenya" to "KE"), "lesotho" to ("Lesotho" to "LS"),
            "liberia" to ("Liberia" to "LR"), "libya" to ("Libya" to "LY"), "madagascar" to ("Madagascar" to "MG"), "malawi" to ("Malawi" to "MW"),
            "mali" to ("Mali" to "ML"), "mauritania" to ("Mauritania" to "MR"), "mauritius" to ("Mauritius" to "MU"), "morocco" to ("Morocco" to "MA"),
            "mozambique" to ("Mozambique" to "MZ"), "namibia" to ("Namibia" to "NA"), "niger" to ("Niger" to "NE"), "nigeria" to ("Nigeria" to "NG"),
            "rwanda" to ("Rwanda" to "RW"), "saint-helena-ascension-and-tristan-da-cunha" to ("St Helena, Ascension & Tristan da Cunha" to "SH"),
            "sao-tome-and-principe" to ("São Tomé & Príncipe" to "ST"), "senegal-and-gambia" to ("Senegal & Gambia" to "SN"), "seychelles" to ("Seychelles" to "SC"),
            "sierra-leone" to ("Sierra Leone" to "SL"), "somalia" to ("Somalia" to "SO"), "south-africa" to ("South Africa" to "ZA"), "south-sudan" to ("South Sudan" to "SS"),
            "sudan" to ("Sudan" to "SD"), "swaziland" to ("Eswatini" to "SZ"), "tanzania" to ("Tanzania" to "TZ"), "togo" to ("Togo" to "TG"),
            "tunisia" to ("Tunisia" to "TN"), "uganda" to ("Uganda" to "UG"), "zambia" to ("Zambia" to "ZM"), "zimbabwe" to ("Zimbabwe" to "ZW"),
        )
        for ((p, nc) in africa) add(r("Africa", "africa/$p", nc.first, nc.second))
        val oceania = listOf(
            "australia" to ("Australia" to "AU"), "new-zealand" to ("New Zealand" to "NZ"), "american-oceania" to ("American Oceania (Guam, Samoa…)" to "GU"),
            "cook-islands" to ("Cook Islands" to "CK"), "fiji" to ("Fiji" to "FJ"), "kiribati" to ("Kiribati" to "KI"), "marshall-islands" to ("Marshall Islands" to "MH"),
            "micronesia" to ("Micronesia" to "FM"), "nauru" to ("Nauru" to "NR"), "new-caledonia" to ("New Caledonia" to "NC"), "niue" to ("Niue" to "NU"),
            "palau" to ("Palau" to "PW"), "papua-new-guinea" to ("Papua New Guinea" to "PG"), "polynesie-francaise" to ("French Polynesia" to "PF"),
            "samoa" to ("Samoa" to "WS"), "solomon-islands" to ("Solomon Islands" to "SB"), "tonga" to ("Tonga" to "TO"), "tuvalu" to ("Tuvalu" to "TV"),
            "vanuatu" to ("Vanuatu" to "VU"), "wallis-et-futuna" to ("Wallis & Futuna" to "WF"),
        )
        for ((p, nc) in oceania) add(r("Oceania", "australia-oceania/$p", nc.first, nc.second))

        // ---- regions inside big countries (Geofabrik's own smaller extracts): a much smaller download than the whole country ----
        fun sub(parentId: String, base: String, cc: String, list: List<Triple<String, String, List<String>>>) {
            val par = firstOrNull { it.id == parentId } ?: return
            for ((slug, name, also) in list) add(PackRegion(idOf("$base/$slug"), name, par.group, "$base/$slug", cc, parentId, also))
        }
        fun t(slug: String, name: String, vararg also: String) = Triple(slug, name, also.toList())
        sub("germany", "europe/germany", "DE", listOf(
            t("baden-wuerttemberg", "Baden-Württemberg"), t("bayern", "Bavaria", "Bayern"), t("berlin", "Berlin"), t("brandenburg", "Brandenburg"),
            t("bremen", "Bremen"), t("hamburg", "Hamburg"), t("hessen", "Hesse", "Hessen"), t("mecklenburg-vorpommern", "Mecklenburg-Vorpommern", "Mecklenburg-Western Pomerania"),
            t("niedersachsen", "Lower Saxony", "Niedersachsen"), t("nordrhein-westfalen", "North Rhine-Westphalia", "Nordrhein-Westfalen"),
            t("rheinland-pfalz", "Rhineland-Palatinate", "Rheinland-Pfalz"), t("saarland", "Saarland"), t("sachsen", "Saxony", "Sachsen"),
            t("sachsen-anhalt", "Saxony-Anhalt", "Sachsen-Anhalt"), t("schleswig-holstein", "Schleswig-Holstein"), t("thueringen", "Thuringia", "Thüringen"),
        ))
        sub("france", "europe/france", "FR", listOf(
            t("alsace", "Alsace"), t("aquitaine", "Aquitaine"), t("auvergne", "Auvergne"), t("basse-normandie", "Lower Normandy"), t("bourgogne", "Burgundy", "Bourgogne"),
            t("bretagne", "Brittany", "Bretagne"), t("centre", "Centre-Val de Loire", "Centre"), t("champagne-ardenne", "Champagne-Ardenne"), t("corse", "Corsica", "Corse"),
            t("franche-comte", "Franche-Comté"), t("haute-normandie", "Upper Normandy"), t("ile-de-france", "Île-de-France"), t("languedoc-roussillon", "Languedoc-Roussillon"),
            t("limousin", "Limousin"), t("lorraine", "Lorraine"), t("midi-pyrenees", "Midi-Pyrénées"), t("nord-pas-de-calais", "Nord-Pas-de-Calais"),
            t("pays-de-la-loire", "Pays de la Loire"), t("picardie", "Picardy", "Picardie"), t("poitou-charentes", "Poitou-Charentes"),
            t("provence-alpes-cote-d-azur", "Provence-Alpes-Côte d'Azur"), t("rhone-alpes", "Rhône-Alpes"),
            t("guadeloupe", "Guadeloupe"), t("guyane", "French Guiana", "Guyane"), t("martinique", "Martinique"), t("mayotte", "Mayotte"), t("reunion", "Réunion"),
        ))
        sub("italy", "europe/italy", "IT", listOf(
            t("nord-ovest", "North-West Italy", "Piedmont", "Piemonte", "Aosta Valley", "Valle d'Aosta", "Liguria", "Lombardy", "Lombardia"),
            t("nord-est", "North-East Italy", "Trentino-Alto Adige", "Trentino-South Tyrol", "Veneto", "Friuli-Venezia Giulia", "Friuli Venezia Giulia", "Emilia-Romagna"),
            t("centro", "Central Italy", "Tuscany", "Toscana", "Umbria", "Marche", "Lazio"),
            t("sud", "Southern Italy", "Abruzzo", "Molise", "Campania", "Apulia", "Puglia", "Basilicata", "Calabria"),
            t("isole", "Sicily & Sardinia", "Sicily", "Sicilia", "Sardinia", "Sardegna"),
        ))
        sub("spain", "europe/spain", "ES", listOf(
            t("andalucia", "Andalusia", "Andalucía"), t("aragon", "Aragon", "Aragón"), t("asturias", "Asturias"), t("cantabria", "Cantabria"),
            t("castilla-la-mancha", "Castilla-La Mancha"), t("castilla-y-leon", "Castile and León", "Castilla y León"), t("cataluna", "Catalonia", "Cataluña", "Catalunya"),
            t("ceuta", "Ceuta"), t("extremadura", "Extremadura"), t("galicia", "Galicia"), t("islas-baleares", "Balearic Islands", "Illes Balears"),
            t("la-rioja", "La Rioja"), t("madrid", "Madrid", "Community of Madrid"), t("melilla", "Melilla"), t("murcia", "Murcia", "Region of Murcia"),
            t("navarra", "Navarre", "Navarra"), t("pais-vasco", "Basque Country", "País Vasco", "Euskadi"), t("valencia", "Valencia", "Valencian Community"),
        ))
        sub("poland", "europe/poland", "PL", listOf(
            t("dolnoslaskie", "Lower Silesia", "Lower Silesian"), t("kujawsko-pomorskie", "Kuyavia-Pomerania", "Kuyavian-Pomeranian"), t("lodzkie", "Łódź", "Lodz"),
            t("lubelskie", "Lublin"), t("lubuskie", "Lubusz"), t("malopolskie", "Lesser Poland"), t("mazowieckie", "Masovia", "Masovian"), t("opolskie", "Opole"),
            t("podkarpackie", "Subcarpathia", "Subcarpathian"), t("podlaskie", "Podlaskie", "Podlachia"), t("pomorskie", "Pomerania", "Pomeranian"),
            t("slaskie", "Silesia", "Silesian"), t("swietokrzyskie", "Holy Cross", "Świętokrzyskie"), t("warminsko-mazurskie", "Warmia-Masuria", "Warmian-Masurian"),
            t("wielkopolskie", "Greater Poland"), t("zachodniopomorskie", "West Pomerania", "West Pomeranian"),
        ))
        sub("netherlands", "europe/netherlands", "NL", listOf(
            t("drenthe", "Drenthe"), t("flevoland", "Flevoland"), t("friesland", "Friesland", "Fryslân"), t("gelderland", "Gelderland"), t("groningen", "Groningen"),
            t("limburg", "Limburg"), t("noord-brabant", "North Brabant", "Noord-Brabant"), t("noord-holland", "North Holland", "Noord-Holland"),
            t("overijssel", "Overijssel"), t("utrecht", "Utrecht"), t("zeeland", "Zeeland"), t("zuid-holland", "South Holland", "Zuid-Holland"),
        ))
        sub("united-kingdom-england", "europe/united-kingdom/england", "GB", listOf(
            "bedfordshire", "berkshire", "bristol", "buckinghamshire", "cambridgeshire", "cheshire", "cornwall", "cumbria", "derbyshire", "devon", "dorset",
            "durham", "east-sussex", "east-yorkshire-with-hull", "essex", "gloucestershire", "greater-london", "greater-manchester", "hampshire",
            "herefordshire", "hertfordshire", "isle-of-wight", "kent", "lancashire", "leicestershire", "lincolnshire", "merseyside", "norfolk",
            "north-yorkshire", "northamptonshire", "northumberland", "nottinghamshire", "oxfordshire", "rutland", "shropshire", "somerset",
            "south-yorkshire", "staffordshire", "suffolk", "surrey", "tyne-and-wear", "west-midlands", "west-sussex", "west-yorkshire", "wiltshire", "worcestershire",
        ).map { slug -> when (slug) {
            "durham" -> t(slug, "County Durham", "Durham")
            "bristol" -> t(slug, "Bristol", "City of Bristol")
            "east-yorkshire-with-hull" -> t(slug, "East Yorkshire & Hull", "East Riding of Yorkshire", "Kingston upon Hull")
            "greater-london" -> t(slug, "Greater London", "London")
            else -> t(slug, title(slug))
        } })
        sub("russia", "russia", "RU", listOf(
            t("central-fed-district", "Central Russia (Moscow)", "Moscow"), t("northwestern-fed-district", "North-West Russia (St Petersburg)", "Saint Petersburg"),
            t("south-fed-district", "Southern Russia"), t("north-caucasus-fed-district", "North Caucasus"), t("volga-fed-district", "Volga"),
            t("ural-fed-district", "Ural"), t("siberian-fed-district", "Siberia"), t("far-eastern-fed-district", "Far East Russia"),
            t("kaliningrad", "Kaliningrad", "Kaliningrad Oblast"), t("crimean-fed-district", "Crimea"),
        ))
        sub("india", "asia/india", "IN", listOf(
            t("northern-zone", "Northern India"), t("north-eastern-zone", "North-East India"), t("eastern-zone", "Eastern India"),
            t("central-zone", "Central India"), t("western-zone", "Western India"), t("southern-zone", "Southern India"),
        ))
        sub("japan", "asia/japan", "JP", listOf(
            t("hokkaido", "Hokkaido"), t("tohoku", "Tohoku"), t("kanto", "Kanto (Tokyo)", "Tokyo"), t("chubu", "Chubu"), t("kansai", "Kansai (Osaka)", "Osaka", "Kyoto"),
            t("chugoku", "Chugoku"), t("shikoku", "Shikoku"), t("kyushu", "Kyushu"),
        ))
        sub("indonesia", "asia/indonesia", "ID", listOf(
            t("java", "Java", "Jawa", "Jakarta"), t("sumatra", "Sumatra"), t("kalimantan", "Kalimantan"), t("sulawesi", "Sulawesi"),
            t("nusa-tenggara", "Bali & Nusa Tenggara", "Bali"), t("maluku", "Maluku"), t("papua", "Papua"),
        ))
        sub("brazil", "south-america/brazil", "BR", listOf(
            t("sudeste", "South-East Brazil", "São Paulo", "Rio de Janeiro", "Minas Gerais", "Espírito Santo"), t("sul", "South Brazil", "Paraná", "Santa Catarina", "Rio Grande do Sul"),
            t("nordeste", "North-East Brazil", "Bahia", "Pernambuco", "Ceará"), t("norte", "North Brazil", "Amazonas", "Pará"),
            t("centro-oeste", "Central-West Brazil", "Federal District", "Goiás", "Mato Grosso"),
        ))
    }

    /** The regions inside the area [id] (Germany's states...), or none. */
    fun regionsOf(id: String): List<PackRegion> = all.filter { it.parent == id }

    private fun norm(s: String): String = java.text.Normalizer.normalize(s.lowercase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), " ")
        .replace(Regex("\\b(county|voivodeship|province|oblast|region|state of|autonomous community|prefecture)\\b"), " ").trim().replace(Regex(" +"), " ")

    /**
     * The area to suggest for where you are, and the bigger area it's part of (Bavaria, and all of Germany; Kent, and England). Works it
     * out from your position with OpenStreetMap's place lookup (one request, made when the picker opens). Null: not known (no signal).
     */
    fun nearYou(p: LL): Pair<PackRegion, PackRegion?>? {
        // (the lookup may give these islands as the Netherlands, which they belong to)
        if (inDutchCaribbean(p)) return byId("dutch-caribbean") to byId("central-america")
        val c = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=10&addressdetails=1&accept-language=en&lat=${p.lat}&lon=${p.lon}")
            .openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "HorizonNav/1.0")
        val body = try { if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else return null } finally { c.disconnect() }
        val a = org.json.JSONObject(body).optJSONObject("address") ?: return null
        val cc = a.optString("country_code").uppercase()
        if (cc.isBlank()) return null
        // the names of where you are, most local first
        val names = listOf("county", "state_district", "city", "state", "region", "province", "country").mapNotNull { k -> a.optString(k).takeIf { it.isNotBlank() }?.let(::norm) }
        fun matches(r: PackRegion): Boolean = (listOf(r.name) + r.also).map(::norm).any { n -> n.length >= 4 && names.any { it == n || it.contains(n) } }
        val inCountry = all.filter { it.country.equals(cc, true) && it.id != "ew" && it.id != "great-britain" }
        // a region inside a country first (Bavaria), then a smaller whole area (a US state, Scotland), then the country
        val region = inCountry.filter { it.parent.isNotBlank() && matches(it) }.maxByOrNull { (listOf(it.name) + it.also).maxOf { n -> norm(n).length } }
        if (region != null) return region to byId(region.parent)
        val area = inCountry.filter { it.parent.isBlank() && matches(it) }.minByOrNull { if (all.any { r -> r.parent == it.id }) 1 else 0 }
        if (area != null) return area to (if (cc == "US" || cc == "CA") null else suggestFor(cc)?.takeIf { it.id != area.id })
        val whole = suggestFor(cc) ?: return null
        return whole to null
    }

    /** Aruba, Curaçao and Bonaire, or Sint Maarten, Saba and Statia (the same boxes as "Build country packs" cuts out, without Venezuela's coast). */
    internal fun inDutchCaribbean(p: LL) = p.lat in 11.95..12.70 && p.lon in -70.15..-68.10 && !(p.lat < 12.25 && p.lon < -69.6) || p.lat in 17.42..18.15 && p.lon in -63.30..-62.75

    /** The country's two letters from OpenStreetMap's place lookup, asked with the position rounded to about a kilometre; null: not known. */
    fun countryAt(lat: Double, lon: Double): String? {
        val at = java.lang.String.format(java.util.Locale.ROOT, "lat=%.2f&lon=%.2f", lat, lon)
        val c = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=3&addressdetails=1&$at").openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "HorizonNav/1.0")
        val body = try { if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else return null } finally { c.disconnect() }
        return org.json.JSONObject(body).optJSONObject("address")?.optString("country_code")?.uppercase()?.takeIf { it.length == 2 }
    }

    /** For searching: no accents or capitals, and "saint" as "st" ("curacao" finds Curaçao, "saint lucia" St. Lucia). */
    private fun plain(s: String) = java.text.Normalizer.normalize(s.lowercase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace("saint ", "st ").replace("st. ", "st ")

    /**
     * The areas that match what was typed, each with the name it was found by when that isn't its own: another name for it, or a country or
     * island inside it. Countries are found by their name in English and in [language].
     */
    fun find(typed: String, language: java.util.Locale = java.util.Locale.ENGLISH): List<Pair<PackRegion, String>> {
        val q = plain(typed.trim()); if (q.isEmpty()) return emptyList()
        return all.mapNotNull { r ->
            if (plain(r.name).contains(q)) return@mapNotNull r to ""
            val codes = if (r.parent.isBlank() && r.country !in listOf("US", "CA")) r.covers + r.country else r.covers
            val names = r.also + codes.filter { it.isNotBlank() }.flatMap { c -> java.util.Locale("", c).let { l -> listOf(l.getDisplayCountry(java.util.Locale.ENGLISH), l.getDisplayCountry(language)) } }
            val hit = names.filter { plain(it).contains(q) }.distinctBy { plain(it) }
            if (hit.isNotEmpty()) r to hit.take(3).joinToString(", ") else if (plain(r.group).contains(q)) r to "" else null
        }
    }

    private fun title(s: String) = s.split('-').joinToString(" ") { w -> if (w == "of" || w == "and") w else w.replaceFirstChar { it.uppercase() } }

    /** The area with this id; one that isn't in the list (built by hand) gets its id as its name. */
    fun byId(id0: String): PackRegion = (if (id0 == "gb") "great-britain" else id0).let { id -> all.firstOrNull { it.id == id }
        ?: PackRegion(id, id.replace('_', ' ').replace('-', ' ').replaceFirstChar { it.uppercase() }, "Other", "", "") }

    /** The best guess at a pack for the country you're in (GB → England & Wales). */
    fun suggestFor(cc: String): PackRegion? = when (cc.uppercase()) {
        "", "US", "CA" -> null          // these are split by state / province: let the person pick
        "GB" -> byId("ew")
        else -> all.firstOrNull { it.country.equals(cc, true) } ?: all.filter { cc.uppercase() in it.covers }.minByOrNull { it.covers.size }   // (the smallest: Curaçao's own area before all of Central America)
    }

    /**
     * Whether the pack for [r] has been built and published yet: its routing, map and search files are all there (they are built
     * side by side, so one can arrive before the others). Returns null when it couldn't be checked (no signal).
     */
    /** Whether the speed limit file has been published for [r] (so an older download can pick it up with Update). Null: couldn't check. */
    fun hasExtras(r: PackRegion): Boolean? = try {
        val c = URL("${r.extrasUrl}/limits.bin").openConnection() as HttpURLConnection
        c.requestMethod = "HEAD"; c.connectTimeout = 10000; c.readTimeout = 10000; c.instanceFollowRedirects = true
        val ok = c.responseCode in 200..299
        c.disconnect()
        ok
    } catch (e: Exception) { null }

    /**
     * Whether newer map data has been published for [r] than what's in [d] (the downloaded area's folder): a rebuilt pack, or speed
     * limit / camera files that are new or have been redone since. Null when it couldn't be checked (no signal).
     */
    fun newerOnline(r: PackRegion, d: java.io.File): Boolean? = try {
        fun head(u: String): Long? {
            val c = URL(u).openConnection() as HttpURLConnection
            c.requestMethod = "HEAD"; c.connectTimeout = 10000; c.readTimeout = 10000; c.instanceFollowRedirects = true
            val ok = c.responseCode in 200..299
            val lm = c.lastModified
            c.disconnect()
            return if (ok) lm else null
        }
        // (a new build goes up file by file over some hours: it's offered once it has settled, so nobody gets half of it)
        fun fresh(published: Long, had: Long, slack: Long) = isNewer(published, had, slack, System.currentTimeMillis())
        var newer = false
        // the routing data (rebuilt with the rest of the pack): published well after this copy was downloaded
        val tiles = java.io.File(d, "tiles.tar")
        val t = head("${r.url}/tiles.tar") ?: head("${r.url}/tiles.tar.part00")
        if (t != null && tiles.exists() && fresh(t, tiles.lastModified(), 3_600_000L)) newer = true
        // speed limits and cameras: new for this area, or redone since they were downloaded
        if (!newer) for (name in listOf("limits.bin", "cameras.tsv")) {
            val h = head("${r.extrasUrl}/$name") ?: continue
            val f = java.io.File(d, name)
            if (!f.exists() || fresh(h, f.lastModified(), 600_000L)) { newer = true; break }
        }
        // UK postcodes (every postcode in Great Britain, from Ordnance Survey, redone each quarter) and US ZIP codes (from the
        // Census Bureau): new for older packs. Only the postcode file is downloaded then: the pack's other files are kept when
        // they haven't changed
        // (not for an area with search files: its postcodes are in those, and the old postcode list was removed)
        if (!newer && (r.country.equals("GB", true) || r.country.equals("US", true)) && !OfflineSearchDb.hasFiles(d)) {
            val h = head("${r.extrasUrl}/postcodes.tsv") ?: (if (r.extrasUrl != r.url) head("${r.url}/postcodes.tsv") else null)
            val f = java.io.File(d, "postcodes.tsv")
            if (h != null && (!f.exists() || fresh(h, f.lastModified(), 600_000L))) newer = true
        }
        newer
    } catch (e: Exception) { null }

    internal const val SETTLE_MS = 12 * 3_600_000L

    /** Whether a file [published] then is newer than the copy from [had], and has been up long enough for the rest of its build to be there. */
    internal fun isNewer(published: Long, had: Long, slack: Long, now: Long) = published > 0L && published > had + slack && published < now - SETTLE_MS

    fun available(r: PackRegion): Boolean? = try {
        fun has(name: String): Boolean {
            val c = URL("${r.url}/$name").openConnection() as HttpURLConnection
            c.requestMethod = "HEAD"; c.connectTimeout = 10000; c.readTimeout = 10000; c.instanceFollowRedirects = true
            val ok = c.responseCode in 200..299
            c.disconnect()
            return ok
        }
        // the old Great Britain pack came from the older workflow, where the map was optional: the routing files are enough there
        if (r.id == "gb") has("valhalla.json")
        else has("valhalla.json") && (has("map.pmtiles") || has("map.pmtiles.part00")) && (has("places.tsv") || has("places.tsv.part00"))
    } catch (e: Exception) { null }
}
