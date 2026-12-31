package com.headunit.launcher.ui

// Which settings a page opens with; the rest wait under its More settings row (see MorePage). By page number, as in SettingsIndex.

private val basics: Map<Int, List<String>> = mapOf(
    13 to listOf("App theme", "Text and button size", "Brightness", "Dim the screen at night", "Full screen", "Keep the screen on"),
    0 to listOf("Day and night", "Colours", "Satellite"),
    19 to listOf("Auto zoom", "Default zoom", "Tilt on a wide screen", "Tilt on a tall screen", "Zoom in on lanes before a junction"),
    1 to listOf("3D buildings", "3D landmarks", "Trees in parks", "Hill shading", "Street lamps", "Seasonal decorations"),
    2 to listOf("Live weather", "Rain on the map", "Snow on the map", "Rain radar layer"),
    3 to listOf("Live traffic", "Traffic lights", "Speed cameras and roadworks", "Petrol stations", "Chargers", "Car parks", "Saved places on the map"),
    4 to listOf("Locator", "Car type", "Car colour", "Arrow colour", "Car size", "Route line colour", "Route line at night"),
    6 to listOf("Lane guidance on the turn card", "Next turn on the turn card", "Lanes on the map", "Route bar on the trip card", "Parking near your destination"),
    20 to listOf("Your speed next to the limit", "Speed limit and speedometer size", "Show speed limits", "Upcoming speed limits", "Warn when over the limit", "Warn when over by", "Say when the limit changes"),
    9 to listOf("Speed position", "Turn card", "Trip card", "Speedometer", "Card size", "Button size", "Text size"),
    7 to listOf("Speed cameras", "Camera warning distance", "Average speed checks", "Roadworks and incidents", "How early to warn", "Speed bumps", "Sharp bends", "Schools at school-run times", "Show reports from other drivers"),
    8 to listOf("Spoken guidance", "Say road names", "Voice and language", "Volume", "Chime volume", "Voice boost"),
    5 to listOf("Vehicle", "Avoid toll roads", "Avoid motorways", "Avoid ferries", "Avoid unpaved roads", "Offer faster routes", "Auto-start route countdown"),
    10 to listOf("Home", "Work", "Add a place", "Import Google Maps", "My routes", "Recent destinations", "Suggest where you're going", "Pair a phone"),
    11 to listOf("Your fuel", "Suggest a fuel stop", "Suggest a fuel stop on long trips", "Fuel brands", "Your brands", "Fuel economy (miles per gallon)", "Fuel use (litres per 100 km)", "Efficiency (miles per kWh)", "Efficiency (km per kWh)", "Usable battery (kWh)"),
    14 to listOf("Not showing in Android Auto?", "Overall size on the car screen", "Turn card", "Speedometer", "Trip card", "Use the car's GPS", "Microphone"),
)

/** Settings that only show once one of the basics is set a certain way: they stay beside it. (Not all are in the settings search.) */
private val followUps: Map<Int, List<String>> = mapOf(
    0 to listOf("Night starts at", "Day starts at"),
    4 to listOf("Model shape", "3D model file", "Turn", "Picture", "Arrow size", "Model size", "Picture size"),
    5 to listOf("Short trips: under", "Height", "Width", "Length", "Weight", "Axle weight", "Hazardous goods"),
    10 to listOf("Import Google Maps into", "New group"),
    14 to listOf("Car screen size"),
)

/** The titles (in English) of the settings page [section] opens with, or null for a page that shows everything. */
internal fun basicSettings(section: Int, fuelKeys: Boolean = false): List<String>? {
    val b = basics[section] ?: return null
    // (the fuel prices' own row is only worth its place once their keys are in)
    return b + followUps[section].orEmpty() + (if (section == 11 && fuelKeys) listOf("Prices") else emptyList())
}
