package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LoveMessageGenerator {
    private const val PREFS_NAME = "secure_notes_prefs"
    private const val KEY_DAILY_LOVE_MSG = "daily_love_message"
    private const val KEY_USED_MSG_HASHES = "used_love_message_hashes"

    // Expanded natural Telugish (Telugu in English script) sentence pools
    private val teluguOpenings = listOf(
        "Nuvvu naa jeevithamlo ki vachina tarvatha nenu chaala happy ga unnanu.",
        "Naa day neetho matladithene complete avutundi, nuvvu lekunda naku em thochadu.",
        "Nuvvu naa life lo undadam naku dorikina pedda blessing ra.",
        "Nuvvu lekapothe naa prapancham chaala empty ga untundi.",
        "Naa prathi aalochana neethone modalavutundi, ninnu entho premistunnanu.",
        "Nuvvu thodu unte naku ye tension undadu, entho prasanthamga untundi.",
        "Nee prema naku prathi roju oka kotha energy isthundi ra.",
        "Nuvvu naa life ki ichina happiness nenu eppudoo maruvagalen.",
        "Prathi roju poddunne lechina ventane naa modhati aalochana nuvve.",
        "Neetho unnanni rojulu naa life lo srustinchabaddana best days.",
        "Nuvvu lekunda naa prathi roju chaala bore ga anipisthundi.",
        "Nee naduma nenu unte chaalu, prapancham tho naku pani ledu.",
        "Nuvvu naa kosam thoina prathi chinna vishayam naku chaala special.",
        "Prathi nimisham neetho gadapadanike nenu thapathamaapaduthunnanu.",
        "Nee pilupu vintene naa gundello kotha santosham nindipothundi.",
        "Nuvvu naku dorakadam nenu chesukunna adhrustam ra.",
        "Nee thodu naa jeevithaniki entho goppa velugu ichindi.",
        "Nuvvu naa hrudayamlo chinnappati kalala vachavu ra.",
        "Nee pakkana unte naku edaina sadhinchalane dhairyam vasthundi.",
        "Nuvvu lekunda oka roju gadapadame naku chaala kashtamga untundi."
    )

    private val teluguValues = listOf(
        "Neetho gadhipina prathi nimisham naku chaala special ga anipisthundi.",
        "Nuvvu naku chaala important, ninnu eppudoo chaala premaga chusukuntanu.",
        "Neetho unte naku ye kastam aina chaala chinnadiga anipisthundi.",
        "Ninnu eppudoo navvuthoo chudalani undi, ade naku pedda happiness.",
        "Nuvvu naku entha special o cheppadaniki maatalu saripovu.",
        "Neetho matladina tharvathe naa mood chaala refreshing ga maruthundi.",
        "Nuvvu naa life lo undadame naku sabse best thing.",
        "Prathi roju ninnu inka ekuvva preminchalani pistundi.",
        "Nee chirunavvu chusthe naa chaala tensions anni pothayi.",
        "Nee lanti manchi person naa partner ga raavadam naku chaala adhrustam.",
        "Nee thodu thone nenu ye problem inaa easily solve cheyagalanu.",
        "Nee prema naku ivvadam valla nenu prapanchamlo adhrustavanthudini.",
        "Nuvvu naku ichina support mathram nenu eppudoo marchipolenu.",
        "Nee sneham and prema naku naa life ki real dignity techindi.",
        "Neetho chusaaka prapancham chaala andhamga anipisthundi.",
        "Nee kannullo unde prema naku entho garvamga anipisthundi.",
        "Nuvvu naku unna anni relations lo chaala highest priority.",
        "Nee thodu lekunda nenu epanulu cheyagalanu ani anipinchadhu.",
        "Nee preme naku ee prapanchamlo sabse valuable asset.",
        "Nuvvu thodu unte naa life journey chaala smooth ga aypothundi."
    )

    private val teluguReflections = listOf(
        "Neyyante naku pranam, ninnu eh parissithithilo ina vadulukolenu.",
        "Nee thodu unte chaalu, nenu edaina face cheyagalanu.",
        "Nuvvu pakkana unte aa prasanthathaye veru ra.",
        "Nee prema naku prathi roju kotha hopes isthundi.",
        "Nuvvu naku ichina love and care ki nenu eppudoo thank full ga untanu.",
        "Nee navvu chusthe naa gallery and life rendu bright aypothayi.",
        "Naa life ki real meaning nuvve ichavu ra.",
        "Nee gundello naku sthanam ivvadam nenu chesukunna goppa adhrustam.",
        "Prathi roju ninnu adharishtoo kotha ga preminchadaniki try chesthanu.",
        "Neetho undagane prathi nimisham gadipeyaalani pistundi.",
        "Nee prema naku chaala dhairyaniki, manchi energy ki karanam.",
        "Nee navvuthunna moham chusi naa roju ni start cheyadam naku ishtam.",
        "Neyyante naku entho garvam, entho prema ra.",
        "Nee caring nature chusi nenu eppudoo flat aypothanu.",
        "Nuvvu lekunda nenu oka complete manishi ga undalen.",
        "Nee chinnathanaalaki, nee caring ki nenu fidaa aypoyanu.",
        "Nee pakkana undi nee cheyi pattukoni nadavadam naku chaala ishtam.",
        "Nee gundello unde innocence naku entho mudduga untundi.",
        "Nuvvu naa heart beat, ninnu eppudoo baaga chusukuntanu.",
        "Nee thodu unte naku ee prapanchamlo inka denithonu pani ledu."
    )

    private val teluguClosings = listOf(
        "Love you so much ra, eppudoo ilage naa pakkana undu.",
        "Nenu ninnu chaala chaala premistunnanu, take care dear.",
        "Love you a lot, nuvvu naa life lo best gift ra.",
        "Always love you ra, missing you a lot right now.",
        "Nuvvu naa true happiness, love you to the core.",
        "Love you forever ra, eppudoo ilage navvuthoo undu.",
        "Nuvvu naku chaala praanam, I love you so much.",
        "Love you always, nuvve naa world.",
        "Always yours ra, love you so much.",
        "Love you endlessly dear, happy ga undu.",
        "I love you beyond words, eppudoo navvuthoo undu darling.",
        "Love you so much ra, Take good care of yourself.",
        "Love you to the moon and back, my dear wife.",
        "Nee prema tho naa life ni fill chesinanduku thanks ra, love you.",
        "Love you deeply ra, you are my everything.",
        "Love you unconditionally ra, stay happy always.",
        "Neyyante naku chaala pranam ra, love you a lot.",
        "Forever yours, love you so much my sweet wife.",
        "Love you endlessly ra, missing your sweet smile.",
        "Love you with all my heart and soul ra."
    )

    // English casual sentence pools
    private val englishOpenings = listOf(
        "Having you in my life makes every day so much better.",
        "Just wanted to remind you how much you mean to me.",
        "I was just thinking about you and couldn't help but smile.",
        "Every day with you is a blessing that I'm so grateful for.",
        "You're the first thing on my mind every morning."
    )

    private val englishValues = listOf(
        "You bring so much warmth and happiness into my world.",
        "I love how we can talk about anything and just be ourselves.",
        "You're not just my wife, you're truly my best friend.",
        "Life is just so much sweeter with you by my side."
    )

    private val englishClosings = listOf(
        "Love you so much, today and always.",
        "Thank you for being so amazing. Love you lots!",
        "I love you more than words can say.",
        "Forever grateful for you. Love you!"
    )

    fun getSavedMessage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DAILY_LOVE_MSG, "") ?: ""
    }

    suspend fun generateMessage(context: Context, isTelugu: Boolean = true): String = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        
        // Correctly instantiate a new HashSet to ensure SharedPreferences detects changes
        val storedSet = prefs.getStringSet(KEY_USED_MSG_HASHES, emptySet()) ?: emptySet()
        val usedHashes = HashSet<String>(storedSet)

        var selectedMessage = ""
        var attempts = 0

        while (attempts < 500) {
            val candidate = if (isTelugu) {
                val p1 = teluguOpenings.random()
                val p2 = teluguValues.random()
                val p3 = teluguReflections.random()
                val p4 = teluguClosings.random()
                "$p1 $p2 $p3 $p4"
            } else {
                val p1 = englishOpenings.random()
                val p2 = englishValues.random()
                val p3 = englishClosings.random()
                "$p1 $p2 $p3"
            }

            val hash = candidate.hashCode().toString()
            if (!usedHashes.contains(hash)) {
                selectedMessage = candidate
                usedHashes.add(hash)
                break
            }
            attempts++
        }

        if (selectedMessage.isBlank()) {
            val p1 = teluguOpenings.random()
            val p2 = teluguValues.random()
            val p3 = teluguReflections.random()
            val p4 = teluguClosings.random()
            selectedMessage = "$p1 $p2 $p3 $p4"
            val hash = selectedMessage.hashCode().toString()
            usedHashes.add(hash)
        }

        // Pass a new HashSet so Android SharedPreferences persists the updated set to disk
        prefs.edit()
            .putString(KEY_DAILY_LOVE_MSG, selectedMessage)
            .putStringSet(KEY_USED_MSG_HASHES, HashSet(usedHashes))
            .commit() // Use commit() for synchronous immediate write to disk

        selectedMessage
    }
}
