package com.headunit.launcher

/** Model names keep Saint Nicholas distinct from Santa Claus. English is L.t's fallback until a locale is translated. */
internal object I18nPlusModels {
    private val en = listOf("Hippie Van", "Dolphin", "Saint Nicholas", "Santa’s Sleigh", "4 exclusive 3D models")
    private val t = mapOf(
        "nl" to listOf("Hippiebus", "Dolfijn", "Sinterklaas", "Kerstslee", "4 exclusieve 3D-modellen"),
        "de" to listOf("Hippiebus", "Delfin", "Sankt Nikolaus", "Schlitten des Weihnachtsmanns", "4 exklusive 3D-Modelle"),
        "fr" to listOf("Van hippie", "Dauphin", "Saint Nicolas", "Traîneau du père Noël", "4 modèles 3D exclusifs"),
        "es" to listOf("Furgoneta hippie", "Delfín", "San Nicolás", "Trineo de Papá Noel", "4 modelos 3D exclusivos"),
        "esar" to listOf("Combi hippie", "Delfín", "San Nicolás", "Trineo de Papá Noel", "4 modelos 3D exclusivos"),
        "esmx" to listOf("Combi hippie", "Delfín", "San Nicolás", "Trineo de Santa Claus", "4 modelos 3D exclusivos"),
        "it" to listOf("Furgoncino hippie", "Delfino", "San Nicola", "Slitta di Babbo Natale", "4 modelli 3D esclusivi"),
        "pt" to listOf("Carrinha hippie", "Golfinho", "São Nicolau", "Trenó do Pai Natal", "4 modelos 3D exclusivos"),
        "ptbr" to listOf("Van hippie", "Golfinho", "São Nicolau", "Trenó do Papai Noel", "4 modelos 3D exclusivos"),
        "pl" to listOf("Hipisowski van", "Delfin", "Święty Mikołaj z Miry", "Sanie Mikołaja", "4 ekskluzywne modele 3D"),
        "sv" to listOf("Hippiebuss", "Delfin", "Sankt Nikolaus", "Tomtens släde", "4 exklusiva 3D-modeller"),
        "da" to listOf("Hippiebus", "Delfin", "Sankt Nikolaus", "Julemandens kane", "4 eksklusive 3D-modeller"),
        "nb" to listOf("Hippiebuss", "Delfin", "Sankt Nikolaus", "Julenissens slede", "4 eksklusive 3D-modeller"),
        "fi" to listOf("Hippipaku", "Delfiini", "Pyhä Nikolaos", "Joulupukin reki", "4 eksklusiivista 3D-mallia"),
    )
    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { en.zip(it) } ?: emptyList()
}
