package com.example.util

import kotlin.random.Random

data class DailyThought(
    val text: String,
    val author: String = ""
)

object DailyThoughts {
    val quotes: List<DailyThought> = listOf(
        DailyThought("જે વ્યક્તિ નાની-નાની બચત કરે છે, તે મોટા સપના સરળતાથી પૂરા કરે છે."),
        DailyThought("સફળતા એક દિવસમાં નથી મળતી, પણ દરરોજની મહેનતથી ચોક્કસ મળે છે."),
        DailyThought("ખર્ચ કરતા પહેલા વિચારો — જરૂરિયાત છે કે ફક્ત ઇચ્છા?"),
        DailyThought("સમય અને પૈસાનો સાચો ઉપયોગ કરનાર ક્યારેય પાછો નથી પડતો."),
        DailyThought("નાના પગલાં પણ જો દરરોજ ભરો, તો મંઝિલ દૂર નથી."),
        DailyThought("આજની શિસ્ત આવતીકાલની આઝાદી બને છે."),
        DailyThought("સકારાત્મક વિચાર સાથે શરૂ થયેલો દિવસ હંમેશા સુંદર જાય છે."),
        DailyThought("કમાણી કરતા બચત મહત્વની છે — એ જ મુશ્કેલીના સમયે સાથ આપે છે."),
        DailyThought("ધૈર્ય એ સૌથી મોટી તાકાત છે, જે શાંત રહીને જીત અપાવે છે."),
        DailyThought("તમારા આજના નિર્ણયો તમારું આવતીકાલનું ભવિષ્ય ઘડે છે."),
        DailyThought("જેમણે હાર ન માની, તેમણે એક દિવસ ઇતિહાસ રચ્યો."),
        DailyThought("સપના એ નથી જે ઊંઘમાં આવે, સપના એ છે જે ઊંઘવા ન દે.", "ડો. એ.પી.જે. અબ્દુલ કલામ"),
        DailyThought("જો રસ્તો મુશ્કેલ લાગે, તો સમજી લો તમે સાચી દિશામાં આગળ વધી રહ્યા છો."),
        DailyThought("બીજા સાથે સરખામણી કરવાને બદલે ગઈકાલના તમારા કરતા બહેતર બનો."),
        DailyThought("મહેનતનું ફળ મોડું જરૂર મળે, પણ મીઠું અને પાકું મળે છે."),
        DailyThought("એક રૂપિયો બચાવવો એટલે એક રૂપિયો કમાવવો."),
        DailyThought("હિંમત રાખો, દરેક મોટી શરૂઆત નાના પ્રયાસથી જ થાય છે."),
        DailyThought("જે કામ આજે થઈ શકે, તેને ક્યારેય કાલ પર ન ટાળો."),
        DailyThought("મન શાંત હોય ત્યારે લેવાયેલા નિર્ણયો હંમેશા સાચા પડે છે."),
        DailyThought("તમારો આત્મવિશ્વાસ જ તમારી સૌથી મોટી મૂડી છે."),
        DailyThought("હંમેશા શીખતા રહો — જ્ઞાન ક્યારેય વ્યર્થ જતું નથી."),
        DailyThought("સારા સમયની રાહ ન જુઓ, તમારા પ્રયાસથી સમયને સારો બનાવો."),
        DailyThought("જેટલો ખર્ચ આવકથી ઓછો, એટલું મન વધારે શાંત."),
        DailyThought("દરેક નવી સવાર નવી તક લઈને આવે છે, તેને હસીને વધાવો."),
        DailyThought("નાની ખુશીઓની કદર કરો, જીવન આપોઆપ સુંદર બની જશે."),
        DailyThought("સત્ય અને પ્રામાણિકતાથી કમાયેલો પૈસો હંમેશા સુખ આપે છે."),
        DailyThought("તમારા લક્ષ્ય પર ધ્યાન રાખો, અડચણો આપોઆપ દૂર થઈ જશે."),
        DailyThought("મહેનત, ધૈર્ય અને શ્રદ્ધા — આ ત્રણ સફળતાની ચાવી છે."),
        DailyThought("આજે જે તકલીફ છે, તે આવતીકાલની તમારી તાકાત બનશે."),
        DailyThought("પૈસા તમારા ગુલામ હોવા જોઈએ, માલિક નહીં."),
        DailyThought("એક સારો વિચાર આખા દિવસની દિશા બદલી શકે છે."),
        DailyThought("તમારા પરિવારનું હાસ્ય એ જ સાચી સમૃદ્ધિ છે."),
        DailyThought("નિયમિત હિસાબ રાખવાથી પૈસા ક્યાં જાય છે તે સ્પષ્ટ દેખાય છે."),
        DailyThought("જો તમે વિશ્વાસ રાખો કે થઈ શકે છે, તો અડધી જીત ત્યાં જ થઈ ગઈ."),
        DailyThought("સાદગીથી જીવો, ઊંચા વિચાર રાખો અને સતત આગળ વધો.")
    )

    fun initialIndex(): Int = Random.nextInt(quotes.size)

    fun nextIndex(currentIndex: Int): Int {
        if (quotes.size <= 1) return 0
        var candidate = Random.nextInt(quotes.size)
        if (candidate == currentIndex) {
            candidate = (currentIndex + 1) % quotes.size
        }
        return candidate
    }

    fun getAt(index: Int): DailyThought {
        val safe = ((index % quotes.size) + quotes.size) % quotes.size
        return quotes[safe]
    }
}
