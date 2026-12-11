package com.streamtv.data

/**
 * The shipped alias lists for [PlaylistClassifier]. Brands, places and words only: nothing here is
 * tied to one IPTV provider's playlist layout. Add an alias to the line of its id.
 * Not wired into the app yet.
 */
object DefaultClassificationRegistry {

    /** "id: alias, alias" per line; the id is also the display name until the UI needs labels. */
    private fun defs(lines: String) = lines.trim().lines().map { line ->
        val (id, aliases) = line.split(':', limit = 2)
        ClassificationDefinition(id.trim(), id.trim(), aliases.split(',').map { it.trim() }.toSet())
    }

    private val providers = defs(
        """
        bein: bein, bein sports, beinsports, بي ان, بي ان سبورت
        alkass: al kass, الكأس
        tod: tod, تود
        alwan: alwan, الوان
        solo: solo
        cine: cine, cinema star, سيني برو
        amazon: amazon prime, prime video, أمازون برايم, برايم فيديو
        art: art, أيه ار تي
        weyyak: weyyak, وياك
        shahid: shahid, شاهد
        shoof: shoof, شوف ماكس
        rotana: rotana, روتانا
        hulu: hulu
        majestic: majestic, ماجيستك
        persiana: persiana
        plex: plex
        signal: signal, سيجنال
        mbc: mbc, ام بي سي
        stc: stc, اس تي سي
        shasha: shasha, شاشا
        aljazeera: al jazeera, الجزيرة, aj arabic, اي جي بلس
        atheer: atheer, ather channels, أثير
        osn: osn, او اس ان
        almajd: al majd, المجد
        disney: disney, ديزني
        nickelodeon: nickelodeon, نيكلودين
        starzplay: starzplay, starz play, ستارز بلاي
        netflix: netflix, نتفلكس, نتفليكس
        roya: roya, رؤيا
        marvel: marvel, مارفيل
        wolf: wolf, ولف
        king: king, كينج
        watchbox: watchbox, واتش بوكس
        vivo: vivo, فيفو
        sunrise: sunrise, الشروق
        hbo: hbo, اتش بي او
        alpha: alpha, ألفا
        dazn: dazn
        setanta: setanta
        wwe: wwe
        saran: saran
        exxen: exxen
        blutv: blu tv
        tabii: tabii, تابيي
        sinebox: sinebox
        rtl: rtl
        sky: sky
        magenta: magenta
        canal: canal play, canal plus
        okko: okko
        apple: apple tv, أبل تي في, آبل
        watchit: watch it, watchit, واتش ات
        yango: yango play, yangoplay, يانغو بلاي, يانجو بلاي
        jawwy: jawwy, جوي
        viu: viu, فيو
        iqiyi: iqiyi, اي كيو
        adtv: adtv, اي دي تيفي
        noorplay: noor play, noorplay, نور بلاي, نوربلاي
        hilalplay: hilalplay, هلال بلاي
        crunchyroll: crunchyroll, كرانشي رول
        1001: 1001, مسلسلات1001
        awaan: awaan, أوان
        furja: furja, فرجة
        spacetoon: spacetoon, سبيستون
        """
    )

    private val countries = defs(
        """
        EG: egypt, egyptian, مصر, مصري, مصرية
        SY: syria, syrian, سوريا, سوري, سورية
        LB: lebanon, lebanese, لبنان
        JO: jordan, jordanian, الأردن, أردنية
        PS: palestine, فلسطين
        IQ: iraq, العراق
        SA: saudi, السعودية
        YE: yemen, اليمن
        AE: uae, الإمارات
        QA: qatar, قطر
        KW: kuwait, الكويت
        BH: bahrain, البحرين
        OM: oman, عمان
        SD: sudan, السودان
        LY: libya, ليبيا
        TN: tunisia, تونس
        DZ: algeria, الجزائر
        MA: morocco, المغرب
        MR: mauritania
        SO: somalia
        TR: turkey, turkish, تركيا, تركي, تركية
        IR: iran, iranian, إيران, إيرانية
        IN: india, indian, هندي, هندية
        KR: korea, korean, كوري, كورية
        KU: kurdistan
        DE: germany, deutschland, germany movies, المانية, ألمانية
        FR: france, french movies, فرنسية
        IT: italy, italian movies, ايطالية
        ES: spain, spanish movies, اسبانية
        GB: united kingdom
        US: usa, united states
        CA: canada
        CH: switzerland
        AT: austria
        PL: poland
        HU: hungary
        AL: albania
        RO: romania
        MX: mexico
        CO: colombia
        AR: argentina
        BR: brazil
        PE: peru
        CL: chile
        PT: portugal
        BE: belgium
        NL: netherlands
        SE: sweden
        DK: denmark
        FI: finland
        NO: norway
        MT: malta
        GR: greece
        BG: bulgaria
        RS: serbia
        SI: slovenia
        HR: croatia, hrvatska
        BA: bosnia, bosna
        MK: macedonia
        CZ: czech
        UA: ukraine
        BY: belarus
        RU: russia
        AM: armenia
        AZ: azerbaijan
        AU: australia
        NZ: new zealand, newzealand
        ID: indonesia
        MY: malaysia
        PH: philippines
        PK: pakistan
        AF: afghanistan, afagnstan
        IL: israel, israil
        BO: bolivia
        CU: cuba
        DO: dominican
        EC: ecuador
        LT: lithuania, litvania
        """
    )

    private val regions = defs(
        """
        gulf: gulf, الخليج, خليجية, خليجي
        levant: levantine, levant, شامية, بلاد الشام
        maghreb: maghreb, المغرب العربي, مغرب عربي
        europe: european, أوروبية
        asia: asian, آسيوي, آسيوية
        africa: africa, african
        latam: latino, latin usa, latin america
        caribbean: caribbean
        exyu: ex yu, exyu
        """
    )

    private val genres = defs(
        """
        sports: sport, sports, spor, رياضة, رياضه, الرياضية, league, الدوري, مصارعة, wrestling, ufc, Спорт
        news: news, اخبار, haber, informartion, Новости
        kids: kids, أطفال, اطفال, kinder, enfants, bambini, çocuk, cartoon, cartoons, كرتون, Детские
        movies: movies, movie, cinema, filme, sinema, kino, أفلام, افلام, Кино, Кинозалы
        series: مسلسلات, movie series, foreign series, dizileri
        documentary: documentary, documentation, documentar, docu, dokus, belgesel, nature, وثائقية, وثائقي, الطبيعة, Познавательные
        music: music, musica, müzik, songs, أغاني, itunes art, Музыка
        religion: islamic, quran, christian, dini, إسلامي, إسلامية, إسلاميه, القرآن الكريم, القنوات المسيحية, مسيحية
        entertainment: entertainment, entartainment, diviertissement, eğlence, ent, relax, ترفيهي, الترفهية, Развлекательные
        education: education, educate yourself, التعليم, تعلم لغات, دروس, ثقف نفسك
        cooking: cooking, kitchen, مطبخ, المطبخ
        drama: drama, دراما
        comedy: comedy, كوميدي
        action: action, اكشن, أكشن
        horror: horror, رعب
        crime: crime, جريمة
        scifi: sci fi, خيال علمي
        fantasy: fantasy, خيال
        mystery: mystery, غموض
        anime: anime, انمي, أنمي
        theater: theater, plays, مسرح, مسرحيات
        family: family, عائلية
        war: war, حربية
        western: western, غربية
        biography: سيرة ذاتية
        romance: romantic, رومانسي
        history: historical, تاريخية
        short: short, قصيرة
        tragedy: tragedy, تراجيديا
        classic: أبيض و أسود, old plays
        awards: oscar, الأوسكار
        reality: reality, الواقع, shows, برامج, program
        """
    )

    private val people = defs(
        """
        best_actors: best actors, الممثلون الأفضل
        vin_diesel: vin diesel, فان ديزل
        prabhas: prabhas, برابهاس
        mahmoud_abdel_aziz: mahmoud abdel aziz, محمود عبد العزيز
        karim_abdel_aziz: karim abdel aziz, كريم عبد العزيز
        tamer_hosny: tamer hosny, تامر حسني
        mohamed_ramadan: mohamed ramadan, محمد رمضان
        mohamed_emam: mohamed emam, mohamed imam, محمد إمام
        mohamed_saad: mohamed saad, محمد سعد
        ahmed_helmy: ahmed helmy, أحمد حلمي
        ahmed_elsakka: ahmed el sakka, ahmed elsakka, احمد السقا
        mohamed_henedy: mohamed henedy, mohamed henidy, محمد هنيدي
        adel_emam: adel emam, adel imam, عادل امام
        ahmed_zaki: ahmed zaki, أحمد ذكي, أحمد زكي
        souad_hosny: souad hosny, سعاد حسني
        abdel_halim: abdel halim hafez, abdelhalim hafez, عبد الحليم حافظ
        mahmoud_yassin: mahmoud yassin, محمود ياسين
        nour_elsherif: nour el sherif, nour elsherif, نور الشريف
        ismail_yassin: ismail yassin, إسماعيل ياسين
        naglaa_fathy: naglaa fathy, نجلاء فتحي
        nadia_elgendy: nadia el gendy, nadia elgendy, نادية الجندي
        duraid_lahham: duraid lahham, دريد لحام
        amitabh_bachchan: أميتاب بتشان
        sylvester_stallone: سيلفستر ستالون
        will_smith: ويل سميث
        dicaprio: ليوناردو دي كابريو
        shah_rukh_khan: شاروخان
        liam_neeson: ليام نيسون
        tom_cruise: توم كروز
        nicolas_cage: نيكولاس كيدج
        jackie_chan: جاكي شان
        jason_statham: جاسون ستاثام
        jim_carrey: جيم كاري
        van_damme: فان دام
        steven_seagal: ستيفين سيجال
        johnny_depp: جوني ديب
        bruce_lee: بروس لي
        bruce_willis: بروس ويليس
        angelina_jolie: أنجلينا جولي
        schwarzenegger: أرنولد شوارزنيجر
        """
    )

    private val events = listOf(
        ClassificationDefinition("ramadan", "ramadan", setOf("رمضان")),
        ClassificationDefinition("worldcup", "worldcup", setOf("world cup", "كأس العالم")),
        ClassificationDefinition("matches", "matches", setOf("main matches", "أهم المباريات")),
        ClassificationDefinition("now", "now", setOf("يعرض الآن")),
        ClassificationDefinition("new", "new", setOf("new added", "أضيف حديثا")),
        ClassificationDefinition("year", "year", (2000..2035).map { "movies $it" }.toSet())
    )

    // "BG" is used for Belgium and Bulgaria alike, "BH" for Bosnia, "SL" for Slovenia.
    private val prefixes: Map<String, String> = (
        "tr:TR ku:KU de:DE at:AT usa:US uk:GB ca:CA it:IT fr:FR es:ES pl:PL hu:HU al:AL ro:RO " +
            "mex:MX co:CO arg:AR br:BR nl:NL pe:PE cl:CL pt:PT bg:BG srb:RS sl:SI gr:GR se:SE " +
            "dk:DK mt:MT fi:FI arm:AM cz:CZ hr:HR bh:BA no:NO ukr:UA au:AU ir:IR az:AZ ind:ID " +
            "mal:MY mau:MR phi:PH pak:PK in:IN mac:MK af:AF bls:BY bo:BO cu:CU do:DO ec:EC " +
            "som:SO lv:LT ru:RU il:IL"
        ).split(' ').associate { it.substringBefore(':') to it.substringAfter(':') }

    val registry = PlaylistClassificationRegistry(
        providers = providers,
        countries = countries,
        regions = regions,
        genres = genres,
        people = people,
        events = events,
        countryPrefixes = prefixes,
        // Checked on the channels themselves: "CA ⚡ FRANCE" is French Canada and
        // "NL ⚡NEWZEALAND" holds Dutch channels.
        strongPrefixes = setOf("ca", "nl")
    )
}
