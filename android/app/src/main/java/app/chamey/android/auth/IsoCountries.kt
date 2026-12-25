package app.chamey.android.auth

data class IsoCountry(val code: String, val nameEn: String, val nameRo: String)

object IsoCountries {
    val all: List<IsoCountry> = listOf(
        IsoCountry("RO", "Romania", "România"),
        IsoCountry("MD", "Moldova", "Republica Moldova"),
        IsoCountry("DE", "Germany", "Germania"),
        IsoCountry("FR", "France", "Franța"),
        IsoCountry("IT", "Italy", "Italia"),
        IsoCountry("ES", "Spain", "Spania"),
        IsoCountry("GB", "United Kingdom", "Regatul Unit"),
        IsoCountry("US", "United States", "Statele Unite"),
        IsoCountry("AT", "Austria", "Austria"),
        IsoCountry("BE", "Belgium", "Belgia"),
        IsoCountry("NL", "Netherlands", "Țările de Jos"),
        IsoCountry("IE", "Ireland", "Irlanda"),
        IsoCountry("PL", "Poland", "Polonia"),
        IsoCountry("HU", "Hungary", "Ungaria"),
        IsoCountry("BG", "Bulgaria", "Bulgaria"),
        IsoCountry("GR", "Greece", "Grecia"),
        IsoCountry("PT", "Portugal", "Portugalia"),
        IsoCountry("SE", "Sweden", "Suedia"),
        IsoCountry("DK", "Denmark", "Danemarca"),
        IsoCountry("FI", "Finland", "Finlanda"),
        IsoCountry("CZ", "Czechia", "Cehia"),
        IsoCountry("SK", "Slovakia", "Slovacia"),
        IsoCountry("SI", "Slovenia", "Slovenia"),
        IsoCountry("HR", "Croatia", "Croația"),
        IsoCountry("LT", "Lithuania", "Lituania"),
        IsoCountry("LV", "Latvia", "Letonia"),
        IsoCountry("EE", "Estonia", "Estonia"),
        IsoCountry("CY", "Cyprus", "Cipru"),
        IsoCountry("LU", "Luxembourg", "Luxemburg"),
        IsoCountry("MT", "Malta", "Malta"),
        IsoCountry("CH", "Switzerland", "Elveția"),
        IsoCountry("NO", "Norway", "Norvegia"),
        IsoCountry("IS", "Iceland", "Islanda"),
        IsoCountry("CA", "Canada", "Canada"),
        IsoCountry("AU", "Australia", "Australia"),
        IsoCountry("NZ", "New Zealand", "Noua Zeelandă"),
        IsoCountry("JP", "Japan", "Japonia"),
        IsoCountry("KR", "South Korea", "Coreea de Sud"),
        IsoCountry("BR", "Brazil", "Brazilia"),
        IsoCountry("MX", "Mexico", "Mexic"),
        IsoCountry("AR", "Argentina", "Argentina"),
        IsoCountry("CL", "Chile", "Chile"),
        IsoCountry("CO", "Colombia", "Columbia"),
        IsoCountry("ZA", "South Africa", "Africa de Sud"),
        IsoCountry("IN", "India", "India"),
        IsoCountry("TR", "Türkiye", "Turcia"),
        IsoCountry("UA", "Ukraine", "Ucraina"),
        IsoCountry("RS", "Serbia", "Serbia"),
        IsoCountry("BA", "Bosnia and Herzegovina", "Bosnia și Herțegovina"),
        IsoCountry("AL", "Albania", "Albania"),
        IsoCountry("MK", "North Macedonia", "Macedonia de Nord"),
        IsoCountry("ME", "Montenegro", "Muntenegru"),
        IsoCountry("GE", "Georgia", "Georgia"),
        IsoCountry("IL", "Israel", "Israel"),
        IsoCountry("AE", "United Arab Emirates", "Emiratele Arabe Unite"),
        IsoCountry("SG", "Singapore", "Singapore"),
        IsoCountry("CN", "China", "China"),
        IsoCountry("HK", "Hong Kong", "Hong Kong"),
        IsoCountry("TW", "Taiwan", "Taiwan"),
        IsoCountry("TH", "Thailand", "Thailanda"),
        IsoCountry("VN", "Vietnam", "Vietnam"),
        IsoCountry("PH", "Philippines", "Filipine"),
        IsoCountry("ID", "Indonesia", "Indonezia"),
        IsoCountry("MY", "Malaysia", "Malaysia"),
        IsoCountry("EG", "Egypt", "Egipt"),
        IsoCountry("MA", "Morocco", "Maroc"),
        IsoCountry("NG", "Nigeria", "Nigeria"),
        IsoCountry("KE", "Kenya", "Kenya"),
    )

    fun search(query: String, localeTag: String): List<IsoCountry> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return all
        return all.filter {
            it.code.lowercase().contains(needle) ||
                it.nameEn.lowercase().contains(needle) ||
                it.nameRo.lowercase().contains(needle)
        }
    }

    fun label(country: IsoCountry, localeTag: String): String {
        val name = if (localeTag.startsWith("ro")) country.nameRo else country.nameEn
        return "$name (${country.code})"
    }
}
