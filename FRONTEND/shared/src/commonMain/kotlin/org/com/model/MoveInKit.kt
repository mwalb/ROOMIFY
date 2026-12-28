package org.com.model

import org.com.util.CurrencyUtils

data class MoveInKit(
    val id: String,
    val titleEn: String,
    val titleSw: String,
    val roomType: String, // SINGLE, SELF_CONTAINED, LIVING_ROOM
    val supplierName: String,
    val area: String,
    val verified: Boolean = true,
    val itemsEn: List<String>,
    val itemsSw: List<String>,
    val priceTzs: Double,
    val priceTagEn: String? = null,
    val priceTagSw: String? = null,
    val deliveryInfoEn: String,
    val deliveryInfoSw: String,
    val contactPhone: String = "0712345678",
    val whatsappPhone: String = "255712345678",
    val descriptionEn: String = "",
    val descriptionSw: String = ""
) {
    val formattedPrice: String
        get() = CurrencyUtils.formatTzs(priceTzs)

    fun title(isSwahili: Boolean): String = if (isSwahili) titleSw else titleEn
    fun description(isSwahili: Boolean): String = if (isSwahili) descriptionSw else descriptionEn
    fun items(isSwahili: Boolean): List<String> = if (isSwahili) itemsSw else itemsEn
}

object MoveInKitsRepository {
    val defaultKits = listOf(
        MoveInKit(
            id = "kit_1",
            titleEn = "Single Room Starter Pack",
            titleSw = "Kifurushi cha Chumba Kimoja",
            roomType = "SINGLE",
            supplierName = "Mwenge Modern Woodworks",
            area = "Mwenge, Dar es Salaam",
            verified = true,
            itemsEn = listOf(
                "4x6 Solid Wooden Bed",
                "3-Inch High Density Mattress",
                "Full Window Curtains (2 Pairs)",
                "Study / Computer Table & Chair"
            ),
            itemsSw = listOf(
                "Kitanda cha Mbao 4x6",
                "Godoro la Bodi Inchi 3",
                "Mapazia ya Dirisha (Jozi 2)",
                "Meza na Kiti cha Kusomea"
            ),
            priceTzs = 420_000.0,
            priceTagEn = "Negotiable",
            priceTagSw = "Bei Maelewano",
            deliveryInfoEn = "Free Delivery in Dar",
            deliveryInfoSw = "Usafiri Bure Dar es Salaam",
            contactPhone = "0712345678",
            whatsappPhone = "255712345678",
            descriptionEn = "4x6 bed, mattress, curtains & small table",
            descriptionSw = "Kitanda 4x6, godoro, pazia na meza ndogo"
        ),
        MoveInKit(
            id = "kit_2",
            titleEn = "Self-Contained Setup Pack",
            titleSw = "Kifurushi cha Self-Contained",
            roomType = "SELF_CONTAINED",
            supplierName = "Sinza Craftsmen Workshop",
            area = "Sinza Afrika Sana",
            verified = true,
            itemsEn = listOf(
                "5x6 Bed + Spring Mattress",
                "2-Door Wooden Wardrobe (Kabati)",
                "Study Desk & Reading Lamp",
                "6kg Gas Cylinder + Single Burner Rack"
            ),
            itemsSw = listOf(
                "Kitanda 5x6 + Godoro la Spring",
                "Kabati la Nguo la Mbao (Milango 2)",
                "Dawati la Kusomea & Taa",
                "Mtungi wa Gesi 6kg + Raki ya Kupikia"
            ),
            priceTzs = 890_000.0,
            priceTagEn = "Installments Available",
            priceTagSw = "Lipia Kidogo Kidogo",
            deliveryInfoEn = "Free Delivery & Installation",
            deliveryInfoSw = "Usafiri & Fundi Anafunga Bure",
            contactPhone = "0754123456",
            whatsappPhone = "255754123456",
            descriptionEn = "5x6 bed, wardrobe, desk & gas cylinder",
            descriptionSw = "Kitanda 5x6, kabati, dawati na jiko la gesi"
        ),
        MoveInKit(
            id = "kit_3",
            titleEn = "Living Room Full Pack",
            titleSw = "Kifurushi cha Sebule",
            roomType = "LIVING_ROOM",
            supplierName = "Kariakoo Home Comforts",
            area = "Kariakoo, Dar es Salaam",
            verified = true,
            itemsEn = listOf(
                "L-Shape 5-Seater Sofa Set",
                "Modern Glass Coffee Table",
                "5x6 Bed + High Density Mattress",
                "3-Door Wardrobe + Dressing Mirror",
                "Full Window Curtains & Living Room Carpet"
            ),
            itemsSw = listOf(
                "Sofa Set L-Shape Viti 5",
                "Meza ya Kahawa ya Kioo",
                "Kitanda 5x6 + Godoro la Bodi",
                "Kabati Milango 3 + Kioo cha Kujipamba",
                "Mapazia ya Sebule & Zulia la Sakafuni"
            ),
            priceTzs = 1_150_000.0,
            priceTagEn = "Negotiable",
            priceTagSw = "Bei Maelewano",
            deliveryInfoEn = "Free Transport & Assembly",
            deliveryInfoSw = "Usafiri Bure na Ufungaji",
            contactPhone = "0789123456",
            whatsappPhone = "255789123456",
            descriptionEn = "Sofa, coffee table, carpet & TV stand",
            descriptionSw = "Sofa, meza ya kati, zulia na stendi ya TV"
        ),
        MoveInKit(
            id = "kit_4",
            titleEn = "Single Room Student Kit",
            titleSw = "Kifurushi cha Mwanafunzi (Budget)",
            roomType = "SINGLE",
            supplierName = "UDSM Survey Furniture Hub",
            area = "Mwenge / Survey",
            verified = true,
            itemsEn = listOf(
                "4.5x6 Wooden Bed Frame",
                "Density Mattress",
                "Compact Study Desk",
                "Window Curtains & Extension Cable"
            ),
            itemsSw = listOf(
                "Kitanda 4.5x6 cha Mbao",
                "Godoro Safi la Bodi",
                "Dawati Dogo la Kusomea",
                "Pazia la Dirisha & Waya wa Umeme"
            ),
            priceTzs = 320_000.0,
            priceTagEn = "Fixed Price",
            priceTagSw = "Bei Halisi",
            deliveryInfoEn = "Fundi Delivers & Sets Up",
            deliveryInfoSw = "Fundi Anafunga Mahali Pako",
            contactPhone = "0655123456",
            whatsappPhone = "255655123456",
            descriptionEn = "Student bed, desk & essentials",
            descriptionSw = "Kitanda cha mwanafunzi, dawati na vitu muhimu"
        ),
        MoveInKit(
            id = "kit_5",
            titleEn = "Self-Contained Executive Kit",
            titleSw = "Kifurushi cha Chumba & Choo (Executive)",
            roomType = "SELF_CONTAINED",
            supplierName = "Kijitonyama Interior Hub",
            area = "Kijitonyama, Dar es Salaam",
            verified = true,
            itemsEn = listOf(
                "6x6 Hardwood Bed + Orthopedic Mattress",
                "4-Door Wardrobe with Hangers",
                "Executive Office Desk & Swivel Chair",
                "Smart TV Stand / Console Table",
                "2-Burner Gas Stove + 13kg Gas Cylinder"
            ),
            itemsSw = listOf(
                "Kitanda Mbao Ngumu 6x6 + Godoro Bodi",
                "Kabati Milango 4 ya Nguo",
                "Dawati la Ofisi & Kiti cha Kuzunguka",
                "Meza ya TV / Stand ya TV",
                "Jiko la Gesi Bamba 2 + Mtungi 13kg"
            ),
            priceTzs = 1_280_000.0,
            priceTagEn = "Installments Accepted",
            priceTagSw = "Inalipwa kwa Awamu",
            deliveryInfoEn = "Free Delivery in Dar",
            deliveryInfoSw = "Usafiri Bure Dar es Salaam",
            contactPhone = "0713987654",
            whatsappPhone = "255713987654",
            descriptionEn = "6x6 bed, 4-door wardrobe, office desk & 13kg gas",
            descriptionSw = "Kitanda 6x6, kabati milango 4, dawati la ofisi na mtungi 13kg"
        )
    )

    fun getKitById(id: String): MoveInKit? = defaultKits.find { it.id == id }
}
