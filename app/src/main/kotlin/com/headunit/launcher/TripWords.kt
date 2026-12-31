package com.headunit.launcher

/**
 * A whole trip typed or said in the search bar: "home to supermarket", "from London to Brighton", "von zuhause nach Köln" (decentcarrots,
 * #897). Only the words are cut up here; [NavEngine.search] finds the two places. In the app's own language and in English.
 */
object TripWords {
    /** The start and the end as typed. [from]: it said "from"; [bare]: the word between is a clear "to", not one like "a" or "in". */
    data class Trip(val start: String, val end: String, val from: Boolean, val bare: Boolean)

    // one line per language: from | to, when it's clear by itself | to, only after "from" or a place of yours | home | work
    private val ROWS = """
en|from|to||home,my home,my house,my place,house|work,my work,the office,office,my office
nl|van,vanaf,vanuit|naar||huis,thuis,mijn huis|werk,het werk,mijn werk,kantoor
de|von,vom,ab|nach|zu,zum,zur,bis|zuhause,zu hause,hause,daheim|arbeit,der arbeit,büro,dem büro
fr|de,du,depuis,de la|vers|à,au,aux|maison,la maison,chez moi,domicile|travail,le travail,mon travail,bureau,le bureau
es|de,desde|hasta|a,al|casa,mi casa|trabajo,el trabajo,mi trabajo,oficina,la oficina
it|da,dal,dalla|verso,fino a|a,al,alla,allo,ai|casa,casa mia|lavoro,ufficio
pt|de,do,da,desde|para,até,pra|a,ao,à|casa,minha casa|trabalho,o trabalho,o meu trabalho
gl|de,do,da,desde|ata,para|a,ao,á|casa,a casa,miña casa|traballo,o traballo
ca|de,des de|fins a,cap a|a,al|casa,casa meva|feina,la feina
ro|de la,din,de|spre,până la|la,în|acasă,casă|serviciu,muncă,birou
pl|z,ze,od||do,na|domu,dom|pracy,praca
cs|z,ze,od||do,na,k,ke|domova,domu,domů|práce,práci
sk|z,zo,od||do,na,k,ku|domova,domu,domov|práce,prácu
sl|od,iz,z||do,v,na|doma,dom,domov|službe,službo,dela,delo
hr|od,iz,s||do,u,na|kuće,kuću,doma|posla,posao
sr|od,iz,sa||do,u,na|kuće,kuću|posla,posao
mk|од||до,во,на|дома|работа
bg|от||до,към,в|вкъщи,у дома,дома|работа,работата
ru|от,из,с||до,в,на,к|дома,дом,дому|работы,работа,работу
uk|від,з,із||до,в,у,на|дому,дім,додому|роботи,робота,роботу
el|από,από το,από τη,από την|προς,μέχρι|στο,στη,στην,στον,σε|σπίτι,το σπίτι|δουλειά,τη δουλειά,γραφείο
sv|från|till||hem,hemmet,hemma|jobbet,jobb,arbetet
da|fra|til||hjem,hjemme,hjemmet|arbejde,arbejdet,job
nb|fra|til||hjem,hjemme,hjemmet|jobb,jobben,arbeid
sq|nga|deri në,drejt|te,në,për|shtëpia,shtëpi|puna,punë
lt|nuo,iš||iki,į|namų,namai,namus|darbo,darbas,darbą
fil|mula sa,mula,galing sa,galing|papunta sa,papuntang,hanggang|sa|bahay|trabaho,opisina
id|dari|ke||rumah|kerja,kantor
ms|dari|ke||rumah|kerja,pejabat
vi|từ|đến,tới|về|nhà|công ty,cơ quan,chỗ làm
ar|من|إلى,الى||المنزل,البيت|العمل
he|||אל,עד|הבית,בית|העבודה,עבודה
ur|||سے|گھر|دفتر,کام
tr|||||
th||||บ้าน|ที่ทำงาน
zh||||家|公司
ja||||家,自宅|会社,職場
ko||||집|회사,직장
"""
    private class Lang(val from: List<List<String>>, val bare: List<List<String>>, val after: List<List<String>>, val home: Set<String>, val work: Set<String>)
    private var kept: Pair<String, Lang>? = null
    private val ARROWS = listOf("→", "->", ">", "➔")
    private val HERE = setOf("here", "my location", "current location")
    // (what's said in front of it: "directions from…", "take me from…")
    private val LEAD = Regex("^(?:how do i get|how to get|take me|directions|route|navigate|drive|driving|go|get|travel|plan a route)\\s+(?=\\S)", RegexOption.IGNORE_CASE)
    private val COMMAND = setOf("how do i get", "how to get", "take me", "directions", "route", "navigate", "drive", "go", "get", "head", "place", "places", "somewhere", "way", "add", "welcome")
    // (written without spaces, or with the word after the place)
    private val ZH = Regex("^\\s*[从從由](.+?)[到去](.+)$")
    private val JA = Regex("^\\s*(.+?)から(.+?)(?:まで|へ|に)?\\s*$")
    private val KO = Regex("^\\s*(.+?)(?:에서|부터)\\s*(.+?)(?:까지|으로|로)?\\s*$")
    private val TH = Regex("^\\s*จาก(.+?)(?:ไปยัง|ไปที่|ไป|ถึง)(.+)$")

    private fun base(l: String) = when (l) { "esar", "esmx" -> "es"; "ptbr" -> "pt"; "bs" -> "hr"; "zhs", "zhhk" -> "zh"; else -> l }
    // (letters keep their accents here: "à" is "to" in French, and "a" is "has")
    private fun small(s: String) = s.lowercase().trim(' ', ',', '.', '?', '!')

    @Synchronized private fun load(lang: String): Lang {
        val b = base(lang)
        kept?.let { if (it.first == b) return it.second }
        val rows = ROWS.trim().lines().map { it.split('|') }.filter { it[0] == b || it[0] == "en" }
        fun words(i: Int) = rows.flatMap { it[i].split(',') }.filter { it.isNotBlank() }
        fun parts(i: Int) = words(i).map { it.split(' ') }.sortedByDescending { it.size }
        return Lang(parts(1), parts(2), parts(3), words(4).map { PlaceWords.plain(it) }.toSet(), words(5).map { PlaceWords.plain(it) }.toSet()).also { kept = b to it }
    }

    /** Whether [s] means home, work or where you are: "home", "work", "here", or null. */
    fun slot(s: String, lang: String = L.lang): String? {
        val p = PlaceWords.plain(s)
        if (p.isEmpty()) return null
        val l = load(lang)
        return when {
            p in l.home || p == PlaceWords.plain(L.t("Home")) -> "home"
            p in l.work || p == PlaceWords.plain(L.t("Work")) -> "work"
            p in HERE || p == PlaceWords.plain(L.t("Your location")) -> "here"
            else -> null
        }
    }

    /** The trips [q] could mean, likeliest first; none when it's an ordinary search. [mine]: whether a start is one of your own places. */
    fun parse(q: String, lang: String = L.lang, mine: (String) -> Boolean = { false }): List<Trip> {
        if (q.length < 5 || q.length > 160) return emptyList()
        val out = ArrayList<Trip>()
        fun add(a: String, b: String, from: Boolean, bare: Boolean) {
            val s = a.trim(' ', ',', '.'); val e = b.trim(' ', ',', '.', '?', '!')
            if (s.isEmpty() || e.isEmpty() || small(s) in COMMAND) return
            if (from || bare || mine(s)) out += Trip(s, e, from, bare)
        }
        when (base(lang)) { "zh" -> ZH; "ja" -> JA; "ko" -> KO; "th" -> TH; else -> null }?.find(q)?.let { m -> add(m.groupValues[1], m.groupValues[2], true, true) }
        val l = load(lang)
        var text = q.trim()
        for (i in 0 until 2) text = text.replaceFirst(LEAD, "")
        var w = text.split(Regex("\\s+"))
        fun at(p: List<String>, i: Int) = i + p.size <= w.size && p.indices.all { small(w[i + it]) == p[it] }
        val f = l.from.firstOrNull { at(it, 0) && w.size > it.size + 2 }
        for (skip in if (f != null) listOf(f.size, 0) else listOf(0)) {
            val all = w
            w = w.drop(skip)
            var i = 1
            while (i < w.size - 1) {
                val bare = if (w[i] in ARROWS) listOf(w[i]) else l.bare.firstOrNull { at(it, i) }
                val sep = bare ?: l.after.firstOrNull { at(it, i) }
                if (sep != null && i + sep.size < w.size) add(w.take(i).joinToString(" "), w.drop(i + sep.size).joinToString(" "), skip > 0, bare != null)
                i++
            }
            w = all
        }
        // (one that starts at a place of yours first, then one that says "from", then a clear "to")
        return out.distinct().sortedBy { if (mine(it.start)) 0 else if (it.from && it.bare) 1 else if (it.from) 2 else 3 }
    }
}
