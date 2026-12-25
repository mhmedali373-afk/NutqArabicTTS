package com.nutq.arabictts.data.model

object VoiceCatalog {

    /**
     * Curated Gemini 3.8 TTS studio voices from the official Gemini API Voice Library.
     */
    val geminiVoices: List<GeminiVoiceProfile> = listOf(
        GeminiVoiceProfile("Charon", "خارون", "Informative", "إخباري متزن", "عميق", "الأخبار والوثائقيات"),
        GeminiVoiceProfile("Kore", "كوري", "Firm", "حازم وواضح", "متوسط", "الشروحات الرسمية"),
        GeminiVoiceProfile("Puck", "باك", "Upbeat", "حيوي ومرح", "شبابي", "البودكاست والإعلانات"),
        GeminiVoiceProfile("Zephyr", "زفير", "Bright", "مشرق وصافٍ", "مشرق", "التقديم العصري"),
        GeminiVoiceProfile("Orus", "أوروس", "Firm", "قوي وواثق", "عميق", "العروض والتسويق"),
        GeminiVoiceProfile("Aoede", "أويدي", "Breezy", "سلس ومنعش", "ناعم", "السرد الهادئ"),
        GeminiVoiceProfile("Fenrir", "فنرير", "Excitable", "حماسي", "حيوي", "القصص المشوقة"),
        GeminiVoiceProfile("Leda", "ليدا", "Youthful", "شبابي لطيف", "شبابي", "المحتوى التعليمي"),
        GeminiVoiceProfile("Sulafat", "سُلافات", "Warm", "دافئ وحميمي", "دافئ", "الكتب الصوتية"),
        GeminiVoiceProfile("Sadaltager", "سعد التاجر", "Knowledgeable", "معرفي رصين", "متزن", "المحاضرات والمقالات"),
        GeminiVoiceProfile("Rasalgethi", "رأس الجاثي", "Informative", "توضيحي دقيق", "هادئ", "التقارير العلمية"),
        GeminiVoiceProfile("Achird", "أتشيرد", "Friendly", "ودود وقريب", "دافئ", "خدمة العملاء والحوارات"),
        GeminiVoiceProfile("Alnilam", "النظام", "Firm", "رخيم وثابت", "عميق", "المقدمات الرسمية"),
        GeminiVoiceProfile("Gacrux", "جاكروكس", "Mature", "ناضج وموقر", "عميق", "الروايات والتاريخ"),
        GeminiVoiceProfile("Iapetus", "إيابيتوس", "Clear", "فصيح وواضح", "متوسط", "القراءة التعليمية"),
        GeminiVoiceProfile("Erinome", "إيرينومي", "Clear", "نقي ومحدد", "ناعم", "الكتب والمحتوى الرقمي"),
        GeminiVoiceProfile("Algieba", "الجبهة", "Smooth", "ناعم ومتدفق", "هادئ", "التأمل والخواطر"),
        GeminiVoiceProfile("Despina", "ديسبينا", "Smooth", "انسيابي ولطيف", "ناعم", "القصص والأدب"),
        GeminiVoiceProfile("Vindemiatrix", "فينديمياتريكس", "Gentle", "رقيق وهادئ", "لطيف", "المحتوى الثقافي"),
        GeminiVoiceProfile("Schedar", "صدر", "Even", "متساوي ومريح", "متوازن", "الأخبار اليومية"),
        GeminiVoiceProfile("Umbriel", "أمبريل", "Easy-going", "مريح وطبيعي", "دافئ", "المحادثات اليومية"),
        GeminiVoiceProfile("Sadachbia", "سعد الأخبية", "Lively", "نشيط ومعبر", "حيوي", "الفيديوهات القصيرة")
    )

    val stylePresets: List<StylePreset> = listOf(
        StylePreset(
            id = "natural",
            labelAr = "طبيعي متوازن",
            instructionEn = "natural, clear, well-paced Modern Standard Arabic",
            descriptionAr = "نطق فصيح وهادئ يناسب معظم النصوص"
        ),
        StylePreset(
            id = "news",
            labelAr = "مذيع أخبار",
            instructionEn = "authoritative, crisp broadcast news anchor tone in Arabic",
            descriptionAr = "أداء إذاعي جاد وواضح المخارج"
        ),
        StylePreset(
            id = "podcast",
            labelAr = "بودكاست دافئ",
            instructionEn = "warm, conversational, engaging podcast host style in Arabic",
            descriptionAr = "أسلوب حواري قريب من المستمع"
        ),
        StylePreset(
            id = "storyteller",
            labelAr = "راوي قصص",
            instructionEn = "expressive, atmospheric literary storyteller with natural pauses",
            descriptionAr = "معبر ودرامي للروايات والحكايات"
        ),
        StylePreset(
            id = "educational",
            labelAr = "معلّم وشارح",
            instructionEn = "patient, articulate, slightly slower educational teacher tone",
            descriptionAr = "وتيرة متأنية وواضحة للشرح والتعلم"
        ),
        StylePreset(
            id = "promo",
            labelAr = "إعلاني حماسي",
            instructionEn = "energetic, confident, upbeat commercial voiceover tone",
            descriptionAr = "حماس وإقناع للإعلانات والعروض"
        ),
        StylePreset(
            id = "calm",
            labelAr = "هادئ وتأملي",
            instructionEn = "soft, calm, soothing, slow reflective narration",
            descriptionAr = "صوت خافت ومريح للخواطر والتأمل"
        ),
        StylePreset(
            id = "whisper",
            labelAr = "همس قريب",
            instructionEn = "gentle whispering close-mic tone, slow and calm",
            descriptionAr = "نبرة هامسة ودرامية للمقاطع الخاصة"
        )
    )

    /**
     * Official inline vocal tags supported by Gemini 3.8 TTS models.
     */
    val vocalTags: List<VocalTag> = listOf(
        VocalTag("<short pause>", "وقفة قصيرة"),
        VocalTag("<breath>", "أخذ نَفَس"),
        VocalTag("<sigh>", "تنهد"),
        VocalTag("<laugh>", "ضحكة خفيفة"),
        VocalTag("<cough>", "نحنحة")
    )

    val studioTemplates: List<SampleTemplate> = listOf(
        SampleTemplate(
            id = "podcast_intro",
            titleAr = "مقدمة بودكاست",
            styleId = "podcast",
            text = "مَرْحَباً بِكُمْ في حَلْقَةٍ جَديدَةٍ مِنْ بُودْكاسْت آفاق! <short pause> اليومَ سَنَتَحَدَّثُ عَنْ كَيْفِيَّةِ تَوظيفِ الذَّكاءِ الاصْطِناعِيِّ في صِناعَةِ المُحْتَوى العَرَبِيِّ باحْتِرافِيَّةٍ وَإبْداع."
        ),
        SampleTemplate(
            id = "news_brief",
            titleAr = "نشرة أخبار",
            styleId = "news",
            text = "إِلَيْكُمْ أَبْرَزَ العَناوين: <short pause> أَطْلَقَ فَرِيقٌ مِنْ المُطَوِّرينَ العَرَبِ مَشْرُوعاً جَديداً لِتَحْويلِ النُّصوصِ إلى أَصْواتٍ طَبيعِيَّةٍ تَدْعَمُ الفُصْحى وَاللَّهَجاتِ المَحَلِّيَّةَ بِدِقَّةٍ عالِيَة."
        ),
        SampleTemplate(
            id = "story_short",
            titleAr = "قصة قصيرة",
            styleId = "storyteller",
            text = "في مَساءٍ هادِئٍ مِنْ أَمْسياتِ الشِّتاء، <breath> جَلَسَ الحَكيمُ أَمامَ مَكْتَبِهِ القَديمِ يُقَلِّبُ صَفَحاتِ كِتابٍ مَخْطوط. وَعِنْدَما أَضاءَتِ الشَّمْعَةُ السُّطورَ الأولى، هَمَسَ قائِلاً: إِنَّ الكَلِمَةَ الصّادِقَةَ تَحْيا إلى الأَبَد."
        ),
        SampleTemplate(
            id = "iraqi_friendly",
            titleAr = "أسلوب ودي",
            styleId = "promo",
            text = "هلا بيكم! <short pause> اليوم جايبيلكم تطبيق نُطق، التطبيق اللي يحوّل أي نص عربي إلى صوت واضح وطبيعي خلال ثوانٍ، ويساعدك تصدّر الصوت وتشاركه بكل سهولة."
        )
    )

    val dialogueTemplates: List<DialogueTemplate> = listOf(
        DialogueTemplate(
            id = "tech_chat",
            titleAr = "حوار تقني",
            speakerOneName = "أحمد",
            speakerTwoName = "سارة",
            turns = listOf(
                0 to "أَهْلاً يا سارَة، هَلْ جَرَّبْتِ تِقْنِيَّةَ تَحْويلِ النَّصِّ إلى صَوْتٍ عَرَبِيٍّ بِالتَّشْكيلِ الكامِل؟",
                1 to "نَعَمْ يا أَحْمَد! الفَرْقُ واضِحٌ جِدّاً، <short pause> الصَّوْتُ يَبْدُو طَبيعِيّاً كَأَنَّهُ مُعَلِّقٌ صَوْتِيٌّ في اسْتُودْيو حَقيقِيّ.",
                0 to "رائِع! هَذا سَيُوَفِّرُ عَلَيْنا ساعاتٍ طَويلَةً في إِنْتاجِ البُودْكاسْت وَالفِيديوهاتِ التَّعْليمِيَّة."
            )
        ),
        DialogueTemplate(
            id = "morning_cafe",
            titleAr = "حوار صباحي",
            speakerOneName = "كريم",
            speakerTwoName = "ليلى",
            turns = listOf(
                0 to "صَباحُ الخَيْرِ يا لَيْلى، هَلْ كُلُّ شَيْءٍ جاهِزٌ لِعَرْضِ اليَوْم؟",
                1 to "صَباحُ النُّورِ كَريم، تَقْريباً! <breath> سَجَّلْتُ المُقَدِّمَةَ الصَّوْتِيَّةَ قَبْلَ قَليل، وَالآنَ أُراجِعُ النُّطْقَ النِّهائِيَّ مَعَك."
            )
        )
    )

    fun findVoice(id: String): GeminiVoiceProfile =
        geminiVoices.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: geminiVoices.first()

    fun findStyle(id: String): StylePreset =
        stylePresets.firstOrNull { it.id == id } ?: stylePresets.first()
}
