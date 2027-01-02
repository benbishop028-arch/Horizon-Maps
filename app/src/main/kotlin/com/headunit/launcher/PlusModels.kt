package com.headunit.launcher

/** Single-file 3D locators included with the Play edition, separate from the user's imported model and the stock cars. */
internal object PlusModels {
    data class Model(val id: String, val name: String, val file: String, val side: Double, val phoneScale: Float, val carScale: Float) {
        val asset = "models/plus/$file.glb"
        val uri = "asset://$asset"
    }

    // Longest side of each approved, unmodified GLB in its own units, measured by OwnModel's normal bounding-box rule.
    // Geometry stays untouched; the following phone/car factors set the approved visible size at the existing 100% slider position.
    val models = listOf(
        Model("plus_hippie_van", "Hippie Van", "hippie_van", 5.330659866333008, 1.25f, 1.25f),
        Model("plus_dolphin", "Dolphin", "dolphin", 5.2039313316345215, 1.25f, 1.25f),
        Model("plus_saint_nicholas", "Saint Nicholas", "saint_nicholas", 4.30186653137207, 1.25f, 1.25f),
        Model("plus_santas_sleigh", "Santa’s Sleigh", "santas_sleigh", 5.768777370452881, 1.65f, 1.60f),
    )
    fun get(id: String?): Model? = models.firstOrNull { it.id == id }
    fun offered(offered: Boolean = Plus.offered): List<Model> = if (offered) models else emptyList()
    // Keep the stored choice; a lapsed subscription draws the normal car instead and can restore the model on renewal.
    fun effectiveShape(id: String, looks: Boolean = Plus.looks): String = if (get(id) != null && !looks) "car" else id
    /** Display-specific 100% reference, independent of both user sliders; free and ordinary locators are unchanged. */
    fun scale(id: String?, onCar: Boolean, looks: Boolean = Plus.looks): Float =
        if (looks) get(id)?.let { if (onCar) it.carScale else it.phoneScale } ?: 1f else 1f

    // Only the four known local assets can use the single-file loader. No external URL or arbitrary asset path.
    fun assetPath(uri: String): String? = if (uri.startsWith("asset://models/plus/")) models.firstOrNull { it.uri == uri }?.asset else null
    fun singleFile(path: String): Boolean = path.startsWith("/") || assetPath(path) != null
}
