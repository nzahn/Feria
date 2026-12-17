package com.leaveledger.domain

enum class GermanState(val code: String, val labelDe: String, val labelEn: String) {
    DE("DE", "Bundeseinheitlich (DE)", "Germany — Federal (DE)"),
    DE_BW("DE-BW", "Baden-Württemberg (DE-BW)", "Baden-Württemberg (DE-BW)"),
    DE_BY("DE-BY", "Bayern (DE-BY)", "Bavaria (DE-BY)"),
    DE_BE("DE-BE", "Berlin (DE-BE)", "Berlin (DE-BE)"),
    DE_BB("DE-BB", "Brandenburg (DE-BB)", "Brandenburg (DE-BB)"),
    DE_HB("DE-HB", "Bremen (DE-HB)", "Bremen (DE-HB)"),
    DE_HH("DE-HH", "Hamburg (DE-HH)", "Hamburg (DE-HH)"),
    DE_HE("DE-HE", "Hessen (DE-HE)", "Hesse (DE-HE)"),
    DE_MV("DE-MV", "Mecklenburg-Vorpommern (DE-MV)", "Mecklenburg-Vorpommern (DE-MV)"),
    DE_NI("DE-NI", "Niedersachsen (DE-NI)", "Lower Saxony (DE-NI)"),
    DE_NW("DE-NW", "Nordrhein-Westfalen (DE-NW)", "North Rhine-Westphalia (DE-NW)"),
    DE_RP("DE-RP", "Rheinland-Pfalz (DE-RP)", "Rhineland-Palatinate (DE-RP)"),
    DE_SL("DE-SL", "Saarland (DE-SL)", "Saarland (DE-SL)"),
    DE_SN("DE-SN", "Sachsen (DE-SN)", "Saxony (DE-SN)"),
    DE_ST("DE-ST", "Sachsen-Anhalt (DE-ST)", "Saxony-Anhalt (DE-ST)"),
    DE_SH("DE-SH", "Schleswig-Holstein (DE-SH)", "Schleswig-Holstein (DE-SH)"),
    DE_TH("DE-TH", "Thüringen (DE-TH)", "Thuringia (DE-TH)");

    companion object {
        fun fromCode(code: String?): GermanState =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: DE
    }
}
