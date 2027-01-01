package com.headunit.launcher

/** The brands to tick in Settings › Fuel & charging › Fuel brands (mronion212 #880): the usual ones of each country, and those seen at stations. */
internal object FuelBrandList {
    private val byCountry = mapOf(
        "GB" to "Shell, BP, Esso, Texaco, Tesco, Sainsbury's, Asda, Morrisons, Jet, Gulf, Murco, Applegreen, Moto, Certas, Costco, Harvest Energy, Maxol, Gleaner, Circle K",
        "IE" to "Circle K, Applegreen, Maxol, Texaco, Top Oil, Shell, Emo, Inver, Certa, Campus, Tesco",
        "NL" to "Shell, BP, Esso, TotalEnergies, Circle K, Tango, TinQ, Texaco, Tamoil, Gulf, Avia, Argos, Firezone, Makro, Haan, OK, Q8",
        "BE" to "Shell, TotalEnergies, Q8, Esso, Texaco, Dats 24, Lukoil, Octa+, Gabriëls, Power, Maes, Avia, Carrefour, Esso Express",
        "LU" to "Shell, TotalEnergies, Q8, Esso, Aral, Lukoil, Gulf, Texaco",
        "DE" to "Aral, Shell, Esso, TotalEnergies, JET, AVIA, HEM, star, Agip ENI, OMV, Westfalen, bft, Raiffeisen, Q1, Tankpool24, HOYER, Globus, Classic, Team, Markant, ED, Orlen",
        "AT" to "OMV, BP, Shell, Eni, JET, Avanti, Avia, Turmöl, Genol, Diskont, Hofer, Socar, IQ, Lagerhaus, F. Leitner",
        "CH" to "Migrol, Coop Pronto, Shell, BP, Avia, Socar, Agrola, Tamoil, Eni, Ruedi Rüssel, Esso",
        "FR" to "TotalEnergies, Carrefour, E.Leclerc, Intermarché, Système U, Auchan, Esso Express, Esso, BP, Shell, Avia, Casino, Cora, Elan, Netto, Eni",
        "ES" to "Repsol, Cepsa, Moeve, BP, Shell, Galp, Petroprix, Ballenoil, Plenergy, Carrefour, Campsa, Petronor, Alcampo, Costco, Avia, Q8, Disa, Meroil, Esclatoil, Bonàrea",
        "PT" to "Galp, BP, Repsol, Prio, Cepsa, Moeve, Intermarché, Auchan, Jumbo, Shell, Alves Bandeira, E.Leclerc, Pingo Doce",
        "IT" to "Eni, Agip Eni, Q8, IP, Api-Ip, Esso, Tamoil, TotalErg, Repsol, Shell, Beyfin, Conad, Coop, Costantin, Europam, Retitalia, San Marco Petroli, Pompe Bianche",
        "PL" to "Orlen, BP, Shell, Circle K, Moya, Amic, MOL, Avia, Lotos, Auchan, Pieprzyk, Huzar, Intermarché, Carrefour",
        "CZ" to "MOL, Orlen, Benzina, Shell, OMV, EuroOil, Tank ONO, Robin Oil, Globus, KM Prona, Makro, Avia",
        "SK" to "Slovnaft, OMV, Shell, Orlen, Benzinol, Jurki, G&G, Tesco, MOL",
        "HU" to "MOL, OMV, Shell, Orlen, Auchan, Avia, Mobil Petrol, Oil!, Tesco",
        "SI" to "Petrol, OMV, MOL, Shell, Hofer, Logo, MaxEn, Agip",
        "HR" to "INA, Petrol, Crodux, Tifon, Lukoil, Shell, Adria Oil, Coral",
        "BA" to "INA, Petrol, Hifa, Nestro, OMV, Energopetrol, Gazprom, Shell",
        "RS" to "NIS Petrol, Gazprom, OMV, MOL, Lukoil, EKO, Shell, Knez Petrol, Avia",
        "ME" to "Jugopetrol, EKO, Petrol, INA, Lukoil",
        "MK" to "Makpetrol, OKTA, Lukoil, Pucko Petrol, Detoil",
        "AL" to "Kastrati, Gega, Bolv Oil, Eida, Alpet",
        "RO" to "Petrom, OMV, Rompetrol, Lukoil, MOL, Socar, Gazprom",
        "BG" to "Lukoil, OMV, Shell, Petrol, EKO, Rompetrol, Gazprom, Круиз",
        "GR" to "EKO, BP, Shell, Avin, Aegean, Revoil, ELIN, Jetoil, Silk Oil, ETEKA, Cyclon",
        "CY" to "Petrolina, EKO, Esso, Shell, Staroil",
        "TR" to "Petrol Ofisi, Shell, Opet, BP, TotalEnergies, Aytemiz, TP, Lukoil, Alpet, Sunpet, Moil",
        "SE" to "Circle K, Preem, OKQ8, St1, Ingo, Shell, Tanka, Gulf, Qstar, Din-X",
        "NO" to "Circle K, Esso, YX, Uno-X, Shell, St1, Best, Automat1, Tanken, Driv, Bunker Oil",
        "DK" to "Circle K, OK, Shell, Q8, F24, Uno-X, INGO, OIL! tank & go, Go'on",
        "FI" to "Neste, ABC, St1, Shell, Teboil, SEO, Ysi5",
        "IS" to "N1, Olís, Orkan, ÓB, Atlantsolía, Costco",
        "EE" to "Circle K, Olerex, Alexela, Neste, Terminal, Krooning, Jetoil",
        "LV" to "Circle K, Viada, Neste, Virši, Latvijas Nafta, KOOL, Gotika, Astarte",
        "LT" to "Circle K, Viada, Orlen, Neste, Baltic Petroleum, Emsi, Jozita, Stateta",
        "UA" to "OKKO, WOG, UPG, SOCAR, UKRNAFTA, BRSM-Nafta, AMIC, KLO, Shell, AVANTAGE 7, Parallel",
        "RU" to "Лукойл, Роснефть, Газпромнефть, Татнефть, Газпром, Башнефть, Teboil, ТНК",
        "BY" to "Белоруснефть, А-100, Газпромнефть, Лукойл, Татнефть",
        "US" to "Shell, Chevron, Exxon, Mobil, BP, Costco, Sam's Club, Circle K, 7-Eleven, Marathon, Speedway, Sunoco, Texaco, Valero, Phillips 66, Conoco, 76, Arco, Citgo, Gulf, Wawa, Sheetz, QuikTrip, RaceTrac, Casey's, Kwik Trip, Buc-ee's, Love's, Pilot, Flying J, Murphy USA, Walmart, Sinclair, Getty",
        "CA" to "Petro-Canada, Esso, Shell, Canadian Tire, Costco, Ultramar, Husky, Co-op, Mobil, Pioneer, Irving, Chevron, Circle K, Couche-Tard, Fas Gas, Centex, 7-Eleven",
        "MX" to "Pemex, BP, Shell, Mobil, Repsol, G500, OXXO Gas, Chevron, TotalEnergies, Gulf, Arco, Costco",
        "AR" to "YPF, Shell, Axion, Puma, Gulf, Refinor, Dapsa",
        "CL" to "Copec, Shell, Aramco, Petrobras, Terpel",
        "UY" to "Ancap, Axion, DISA",
        "PE" to "Repsol, Primax, Petroperú, PBF, Pecsa",
        "CO" to "Terpel, Primax, Texaco, Biomax, Petrobras, Esso, Mobil, Zeuss",
        "EC" to "Petroecuador, Primax, Terpel, Masgas",
        "BR" to "Petrobras, Ipiranga, Shell, Ale, BR, Texaco, Total",
        "AU" to "BP, Shell, Ampol, Caltex, 7-Eleven, Mobil, United, Metro, Liberty, EG, Coles Express, Reddy Express, Costco, Puma, Vibe, Budget, Pearl Energy",
        "NZ" to "Z, BP, Mobil, Caltex, Gull, Waitomo, NPD, Challenge, Allied, Pak'nSave, Costco",
        "ZA" to "Engen, Shell, BP, Caltex, Astron Energy, Sasol, TotalEnergies",
        "IN" to "IndianOil, Bharat Petroleum, HP, Hindustan Petroleum, Shell, Nayara, Jio-bp, Essar",
        "PK" to "PSO, Shell, Attock, TotalEnergies, Hascol, GO, Byco",
        "JP" to "ENEOS, 出光, apollostation, コスモ石油, 昭和シェル, キグナス, JA-SS, 太陽石油",
        "KR" to "SK에너지, GS칼텍스, S-OIL, 현대오일뱅크, 알뜰주유소",
        "CN" to "中国石化, 中国石油, 壳牌, 中国海油, BP",
        "TW" to "中油, 台塑, 全國, 台亞, 山隆",
        "HK" to "Shell, Caltex, Esso, Sinopec, PetroChina",
        "TH" to "PTT, Bangchak, Shell, Caltex, PT, Esso, Susco",
        "MY" to "Petronas, Shell, Petron, Caltex, BHPetrol",
        "SG" to "Shell, Esso, Caltex, SPC, Sinopec",
        "ID" to "Pertamina, Shell, BP, Vivo",
        "PH" to "Petron, Shell, Caltex, Seaoil, Phoenix, Unioil, Cleanfuel, Flying V",
        "VN" to "Petrolimex, PVOIL, Mipec, Idemitsu",
        "IL" to "Paz, Delek, Sonol, Ten, Dor Alon",
        "AE" to "ADNOC, ENOC, EPPCO, Emarat",
        "SA" to "Aldrees, Petromin, SASCO, Naft, Aramco",
    )
    private const val ELSEWHERE = "Shell, BP, Esso, TotalEnergies, Mobil, Texaco, Chevron, Caltex, Puma, Q8, Gulf, Eni, Repsol, Lukoil, OMV, Circle K"
    private fun split(s: String) = s.split(", ")
    private val known: List<String> by lazy { (byCountry.values.flatMap { split(it) } + split(ELSEWHERE)).distinctBy { it.lowercase() }.sortedByDescending { it.length } }

    fun of(country: String): List<String> = split(byCountry[country.uppercase()] ?: ELSEWHERE)

    /** The brand in a station's name: one that's known ("Shell Hoofdstraat" is Shell), or a short name of its own. Null for anything else. */
    fun inName(name: String): String? {
        val n = name.trim(); if (n.length < 2) return null
        known.firstOrNull { FuelBrands.hit(FuelBrands.wanted(listOf(it), ""), n) }?.let { return it }
        return n.takeIf { it.length <= 20 && it.none { c -> c.isDigit() || c == ',' || c == ';' } && it.count { c -> c == ' ' } <= 1 }
    }

    /** What the list shows: your own first, then the country's, then those [found] at stations; with [typed], only what has that in it. */
    fun shown(mine: List<String>, country: String, found: Collection<String>, typed: String = ""): List<String> {
        val all = (mine + of(country) + found.mapNotNull { inName(it) }.sortedBy { it.lowercase() }).distinctBy { it.lowercase() }
        val t = typed.trim()
        return if (t.isEmpty()) all else (all + known.filter { k -> all.none { it.equals(k, true) } }).filter { it.contains(t, ignoreCase = true) }
    }

    /** [typed] as a brand to add: null when it's blank or already in [list]. */
    fun toAdd(typed: String, list: List<String>): String? = typed.replace(Regex("[,;]"), " ").trim().take(40).takeIf { t -> FuelBrands.names(t).isNotEmpty() && list.none { it.equals(t, true) } }

    /** [mine] with [brand] put in or taken out. */
    fun flip(mine: List<String>, brand: String): List<String> = if (mine.any { it.equals(brand, true) }) mine.filterNot { it.equals(brand, true) } else mine + brand
}
