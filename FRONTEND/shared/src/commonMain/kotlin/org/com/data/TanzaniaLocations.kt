package org.com.data

object TanzaniaLocations {

    private val regionDistrictMap: Map<String, List<String>> = mapOf(
        "Dar es Salaam" to listOf("Kinondoni", "Ubungo", "Ilala", "Temeke", "Kigamboni"),
        "Arusha" to listOf("Arusha Urban", "Arusha Rural", "Meru", "Karatu", "Monduli", "Longido", "Ngorongoro"),
        "Dodoma" to listOf("Dodoma Municipal", "Chamwino", "Bahi", "Kondoa", "Kongwa", "Chemba", "Mpwapwa"),
        "Mwanza" to listOf("Nyamagana", "Ilemela", "Sengerema", "Magu", "Misungwi", "Kwimba", "Ukerewe"),
        "Morogoro" to listOf("Morogoro Urban", "Kilosa", "Mvomero", "Morogoro Rural", "Gairo", "Kilombero", "Ulanga"),
        "Kilimanjaro" to listOf("Moshi Urban", "Moshi Rural", "Hai", "Rombo", "Siha", "Mwanga", "Same"),
        "Pwani" to listOf("Kibaha", "Bagamoyo", "Kisarawe", "Mkuranga", "Rufiji", "Mafia", "Kibiti"),
        "Zanzibar" to listOf("Mjini", "Magharibi", "Kaskazini A", "Kaskazini B", "Kusini", "Kati"),
        "Mbeya" to listOf("Mbeya City", "Mbeya Rural", "Rungwe", "Kyela", "Chunya", "Mbarali"),
        "Tanga" to listOf("Tanga City", "Muheza", "Korogwe", "Pangani", "Lushoto", "Handeni", "Kilindi", "Mkinga"),
        "Tabora" to listOf("Tabora Municipal", "Nzega", "Igunga", "Urambo", "Sikonge", "Uyui", "Kaliua"),
        "Kigoma" to listOf("Kigoma Urban", "Kasulu", "Kibondo", "Buhigwe", "Uvinza", "Kakonko"),
        "Iringa" to listOf("Iringa Municipal", "Iringa Rural", "Kilolo", "Mufindi"),
        "Kagera" to listOf("Bukoba Municipal", "Bukoba Rural", "Muleba", "Karagwe", "Ngara", "Kyerwa", "Misenyi"),
        "Mtwara" to listOf("Mtwara Municipal", "Masasi", "Newala", "Nanyumbu", "Tandahimba")
    )

    private val districtMtaaMap: Map<String, List<String>> = mapOf(
        // Kinondoni
        "Kinondoni" to listOf(
            "Kinondoni Biafra", "Kinondoni Manyanya", "Kinondoni Mkwajuni", "Ada Estate", "Morocco",
            "Mwananyamala", "Hana Nasif", "Mikocheni A", "Mikocheni B", "Regent Estate",
            "Msasani", "Masaki", "Oysterbay", "Namanga", "Kijitonyama", "Makumbusho",
            "Victoria", "Mwenge", "Survey", "Makongo Juu", "Kawe", "Mbezi Beach Africana",
            "Mbezi Tanki Bovu", "Salasala", "Tegeta", "Kunduchi", "Bahari Beach", "Boko", "Bunju", "Madale", "Magomeni"
        ),
        // Ubungo
        "Ubungo" to listOf(
            "Sinza Mori", "Sinza Palestina", "Sinza Mugabe", "Sinza Kijiweni", "Sinza Kwa Remmy",
            "UDSM Campus", "Mlimani City", "Changanyikeni", "Goba", "Ubungo Riverside", "Ubungo Kibangu",
            "Kimara Korogwe", "Kimara Mwisho", "Kimara Baruti", "Kimara Stopover", "Kimara Temboni",
            "Mbezi Luis", "Kibamba", "Kiluvya", "Mabibo", "Mabibo Farasi", "Manzese"
        ),
        // Ilala
        "Ilala" to listOf(
            "Posta (CBD)", "Kariakoo", "Kisutu", "Upanga Mashariki", "Upanga Magharibi", "Muhimbili",
            "Tabata Bima", "Tabata Segerea", "Tabata Relini", "Tabata Kimanga", "Tabata Chang'ombe",
            "Kinyerezi", "Buguruni", "Kipawa", "Ukonga", "Banana", "Gongo la Mboto", "Pugu", "Chanika"
        ),
        // Temeke
        "Temeke" to listOf(
            "Chang'ombe", "Kurasini", "Tandika", "Temeke Kota", "Kijichi", "Mbagala Rangi Tatu",
            "Mbagala Zakhem", "Mbagala Chamazi", "Yombo Vituka", "Mtoni Kijichi", "Buza", "Toangoma"
        ),
        // Kigamboni
        "Kigamboni" to listOf(
            "Kigamboni Ferry", "Kivukoni Cross", "Kibada", "Kisota", "Mjimwema", "Gezaulole",
            "Tuangoma", "Somangila", "Kimbiji", "Pembamnazi", "Ungindoni"
        ),
        // Arusha Urban
        "Arusha Urban" to listOf(
            "Njiro", "Sakina", "Kaloleni", "Themi", "Sekei", "Uzunguni", "Clock Tower",
            "Kijenge", "Unga Limited", "Sanawari", "Moshono", "Ngarenaro", "Sombetini"
        ),
        // Dodoma Municipal
        "Dodoma Municipal" to listOf(
            "UDOM Campus", "Area D", "Area C", "Kisasa", "Makulu", "Majengo", "Miyuji",
            "Tambukareli", "Kikuyu", "Chimwaga", "Kilimani", "Nzuguni", "Ihumwa", "Nkuhungu"
        ),
        // Nyamagana (Mwanza)
        "Nyamagana" to listOf(
            "Capri Point", "Nyegezi", "SAUT Campus", "Bugando", "Mirongo", "Isamilo",
            "Butimba", "Mabatini", "Mkolani", "Igoma", "Mahina", "Luchelele"
        ),
        // Ilemela (Mwanza)
        "Ilemela" to listOf(
            "Pasiansi", "Nyamanoro", "Kirumba", "Kitangiri", "Buswelu", "Kawekamo", "Kiseke", "Nyakato"
        ),
        // Morogoro Urban
        "Morogoro Urban" to listOf(
            "SUA Campus", "Mzumbe", "Kihonda", "Mazimbu", "Msamvu", "Boma", "Kingolwira",
            "Sabasaba", "Kichangani", "Tubuyu", "Forest"
        ),
        // Moshi Urban
        "Moshi Urban" to listOf(
            "Shanty Town", "KCMC Hospital Area", "MOCU Campus", "Rau", "Pasua", "Soweto",
            "Majengo", "Kiboriloni", "Kiusa", "Boma Mbuzi", "Njoro"
        ),
        // Kibaha (Pwani)
        "Kibaha" to listOf(
            "Maili Moja", "Tumbi", "Kongowe", "Pangani", "Visiga", "Mkuza", "Pic-21", "Mwanalugali"
        ),
        // Bagamoyo (Pwani)
        "Bagamoyo" to listOf(
            "Kaole", "Kiromo", "Dunda", "Majengo", "Fukayosi", "Zinga", "Yombo"
        ),
        // Mjini (Zanzibar)
        "Mjini" to listOf(
            "Stone Town", "Malindi", "Mkunazini", "Shangani", "Kikwajuni", "Forodhani", "Vikokotoni"
        ),
        // Magharibi (Zanzibar)
        "Magharibi" to listOf(
            "Mbweni", "Chukwani", "Fuoni", "Kiembe Samaki", "Bububu", "Kizimbani", "Mwanakwerekwe"
        ),
        // Mbeya City
        "Mbeya City" to listOf(
            "MUST Campus", "Uyole", "Forest", "Mwanjelwa", "Sisimba", "Ilomba", "Iyunga", "Isanga", "Mbalizi"
        ),
        // Tanga City
        "Tanga City" to listOf(
            "Raskazone", "Chumbageni", "Donge", "Usagara", "Ngamiani", "Masiwani", "Sahare"
        )
    )

    fun getRegions(): List<String> = regionDistrictMap.keys.toList()

    fun getDistricts(region: String): List<String> = regionDistrictMap[region] ?: emptyList()

    fun getMtaaList(district: String): List<String> = districtMtaaMap[district] ?: emptyList()
}
