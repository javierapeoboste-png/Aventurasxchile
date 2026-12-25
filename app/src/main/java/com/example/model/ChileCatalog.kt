package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

data class ChileDestination(
    val id: String,
    val name: String,
    val region: String,
    val macrozone: String,
    val latitude: Double,
    val longitude: Double,
    val shortSummary: String,
    val bestSeason: String,
    val badgeTitle: String,
    val stampPoints: Int,
    @DrawableRes val imageRes: Int,
    val highlights: List<String>
)

enum class PoiCategory(val label: String) {
    ATRACTIVO("Atractivos"),
    RESTAURANTE("Restaurantes"),
    EXCURSION("Excursiones")
}

data class ChilePoi(
    val id: String,
    val name: String,
    val destinationId: String,
    val destinationName: String,
    val category: PoiCategory,
    val latitude: Double,
    val longitude: Double,
    val description: String,
    val estimatedDuration: String,
    val priceHintClp: String
)

data class RewardBenefit(
    val id: String,
    val title: String,
    val description: String,
    val requiredPoints: Int,
    val badgeIconName: String
)

object ChileCatalog {
    val tourismTypes = listOf(
        "Aventura y Trekking",
        "Naturaleza y Parques",
        "Gastronomía y Vinos",
        "Cultura y Patrimonio",
        "Astronomía y Desierto",
        "Relax y Termas"
    )

    val destinations = listOf(
        ChileDestination(
            id = "atacama",
            name = "San Pedro de Atacama",
            region = "Antofagasta",
            macrozone = "Norte Grande",
            latitude = -22.9087,
            longitude = -68.1997,
            shortSummary = "Oasis altiplánico rodeado de salares, géiseres, termas naturales y los cielos más despejados del planeta.",
            bestSeason = "Todo el año (abril a noviembre más despejado)",
            badgeTitle = "Guardián del Desierto",
            stampPoints = 150,
            imageRes = R.drawable.img_atacama,
            highlights = listOf("Valle de la Luna", "Géiseres del Tatio", "Lagunas Altiplánicas", "Tour Astronómico")
        ),
        ChileDestination(
            id = "valparaiso",
            name = "Valparaíso y Viña",
            region = "Valparaíso",
            macrozone = "Zona Central",
            latitude = -33.0472,
            longitude = -71.6127,
            shortSummary = "Puerto Patrimonio de la Humanidad famoso por sus cerros coloridos, ascensores históricos y arte urbano frente al Pacífico.",
            bestSeason = "Septiembre a abril",
            badgeTitle = "Navegante del Pacífico",
            stampPoints = 120,
            imageRes = R.drawable.img_valparaiso,
            highlights = listOf("Cerro Alegre", "Cerro Concepción", "La Sebastiana", "Ascensor Artillería")
        ),
        ChileDestination(
            id = "santiago",
            name = "Santiago y Cajón del Maipo",
            region = "Metropolitana",
            macrozone = "Zona Central",
            latitude = -33.4489,
            longitude = -70.6693,
            shortSummary = "Capital cosmopolita al pie de la Cordillera de los Andes, conectada a valles vitivinícolas y termas cordilleranas.",
            bestSeason = "Todo el año",
            badgeTitle = "Cumbre Andina",
            stampPoints = 100,
            imageRes = R.drawable.img_hero_chile,
            highlights = listOf("Cerro San Cristóbal", "Barrio Lastarria", "Embalse El Yeso", "Valle del Maipo")
        ),
        ChileDestination(
            id = "chiloe",
            name = "Isla Grande de Chiloé",
            region = "Los Lagos",
            macrozone = "Sur y Lagos",
            latitude = -42.4824,
            longitude = -73.7643,
            shortSummary = "Archipiélago mítico de iglesias patrimoniales de madera, palafitos sobre el mar, pingüineras y gastronomía chilota.",
            bestSeason = "Noviembre a marzo",
            badgeTitle = "Espíritu Chilote",
            stampPoints = 160,
            imageRes = R.drawable.img_chiloe,
            highlights = listOf("Palafitos de Castro", "Parque Nacional Chiloé", "Iglesias Patrimoniales", "Muelle de las Almas")
        ),
        ChileDestination(
            id = "torres_paine",
            name = "Torres del Paine",
            region = "Magallanes",
            macrozone = "Patagonia Austral",
            latitude = -50.9423,
            longitude = -73.4068,
            shortSummary = "Reserva de la Biosfera icónica con macizos de granito, glaciares milenarios y lagos turquesa en el fin del mundo.",
            bestSeason = "Octubre a abril",
            badgeTitle = "Pionero Austral",
            stampPoints = 220,
            imageRes = R.drawable.img_torres_paine,
            highlights = listOf("Mirador Base Torres", "Glaciar Grey", "Salto Grande", "Lago Pehoé")
        ),
        ChileDestination(
            id = "pucon",
            name = "Pucón y Villarrica",
            region = "La Araucanía",
            macrozone = "Sur y Lagos",
            latitude = -39.2822,
            longitude = -71.9543,
            shortSummary = "Capital del turismo aventura entre volcanes activos, lagos cristalinos, bosques de araucarias y termas geométricas.",
            bestSeason = "Todo el año",
            badgeTitle = "Explorador Araucano",
            stampPoints = 140,
            imageRes = R.drawable.img_hero_chile,
            highlights = listOf("Parque Nacional Huerquehue", "Volcán Villarrica", "Ojos del Caburgua", "Termas")
        )
    )

    val pois = listOf(
        ChilePoi(
            id = "poi_valle_luna",
            name = "Valle de la Luna",
            destinationId = "atacama",
            destinationName = "San Pedro de Atacama",
            category = PoiCategory.ATRACTIVO,
            latitude = -22.9175,
            longitude = -68.2889,
            description = "Paisaje lunar de dunas y salares dentro de la Reserva Nacional Los Flamencos.",
            estimatedDuration = "3 a 4 horas",
            priceHintClp = "Entrada CONAF ~$10.800 CLP"
        ),
        ChilePoi(
            id = "poi_adobe_atacama",
            name = "Adobe Restaurante",
            destinationId = "atacama",
            destinationName = "San Pedro de Atacama",
            category = PoiCategory.RESTAURANTE,
            latitude = -22.9110,
            longitude = -68.2008,
            description = "Cocina nortina y fogón al aire libre en calle Caracoles.",
            estimatedDuration = "1.5 horas",
            priceHintClp = "$18.000 - $32.000 CLP por persona"
        ),
        ChilePoi(
            id = "poi_tatio",
            name = "Excursión Géiseres del Tatio",
            destinationId = "atacama",
            destinationName = "San Pedro de Atacama",
            category = PoiCategory.EXCURSION,
            latitude = -22.3314,
            longitude = -68.0103,
            description = "Campo geotérmico a más de 4.200 msnm con fumarolas al amanecer.",
            estimatedDuration = "6 horas (salida 05:00)",
            priceHintClp = "Tour ~$45.000 CLP + entrada"
        ),
        ChilePoi(
            id = "poi_cerro_alegre",
            name = "Paseo Yugoslavo y Cerro Alegre",
            destinationId = "valparaiso",
            destinationName = "Valparaíso y Viña",
            category = PoiCategory.ATRACTIVO,
            latitude = -33.0439,
            longitude = -71.6274,
            description = "Mirador patrimonial rodeado de murales, cafés y arquitectura porteña.",
            estimatedDuration = "2 horas",
            priceHintClp = "Acceso gratuito"
        ),
        ChilePoi(
            id = "poi_fauna_valpo",
            name = "Fauna Restaurant",
            destinationId = "valparaiso",
            destinationName = "Valparaíso y Viña",
            category = PoiCategory.RESTAURANTE,
            latitude = -33.0442,
            longitude = -71.6269,
            description = "Terraza panorámica frente a la bahía con pescados y mariscos de la costa central.",
            estimatedDuration = "1.5 horas",
            priceHintClp = "$20.000 - $35.000 CLP"
        ),
        ChilePoi(
            id = "poi_santiago_san_cristobal",
            name = "Parque Metropolitano San Cristóbal",
            destinationId = "santiago",
            destinationName = "Santiago y Cajón del Maipo",
            category = PoiCategory.ATRACTIVO,
            latitude = -33.4253,
            longitude = -70.6333,
            description = "Pulmón verde urbano con teleférico, funicular y vista de 360° hacia los Andes.",
            estimatedDuration = "2.5 horas",
            priceHintClp = "Teleférico ~$5.000 CLP"
        ),
        ChilePoi(
            id = "poi_mercado_central",
            name = "Liguria Lastarria",
            destinationId = "santiago",
            destinationName = "Santiago y Cajón del Maipo",
            category = PoiCategory.RESTAURANTE,
            latitude = -33.4375,
            longitude = -70.6401,
            description = "Clásico de cocina tradicional chilena y ambiente bohemio en el centro cultural.",
            estimatedDuration = "1.5 horas",
            priceHintClp = "$16.000 - $28.000 CLP"
        ),
        ChilePoi(
            id = "poi_cajon_yeso",
            name = "Excursión Embalse El Yeso",
            destinationId = "santiago",
            destinationName = "Santiago y Cajón del Maipo",
            category = PoiCategory.EXCURSION,
            latitude = -33.6744,
            longitude = -70.0911,
            description = "Espejo de agua turquesa a 2.500 msnm en plena cordillera del Maipo.",
            estimatedDuration = "Día completo (8 horas)",
            priceHintClp = "Tour ~$38.000 CLP"
        ),
        ChilePoi(
            id = "poi_palafitos_gamboa",
            name = "Palafitos de Gamboa",
            destinationId = "chiloe",
            destinationName = "Isla Grande de Chiloé",
            category = PoiCategory.ATRACTIVO,
            latitude = -42.4865,
            longitude = -73.7712,
            description = "Casas tradicionales construidas sobre pilotes de luma frente al fiordo de Castro.",
            estimatedDuration = "1.5 horas",
            priceHintClp = "Acceso gratuito"
        ),
        ChilePoi(
            id = "poi_cazador_chiloe",
            name = "Mercado Municipal de Dalcahue",
            destinationId = "chiloe",
            destinationName = "Isla Grande de Chiloé",
            category = PoiCategory.RESTAURANTE,
            latitude = -42.3792,
            longitude = -73.6502,
            description = "Cocinerías frente al canal con curanto, paila marina, milcaos y chapaleles.",
            estimatedDuration = "1.5 horas",
            priceHintClp = "$12.000 - $22.000 CLP"
        ),
        ChilePoi(
            id = "poi_base_torres",
            name = "Sendero Mirador Base Torres",
            destinationId = "torres_paine",
            destinationName = "Torres del Paine",
            category = PoiCategory.EXCURSION,
            latitude = -50.9467,
            longitude = -72.9564,
            description = "Trekking emblemático de alta montaña hasta la laguna glaciar al pie de las Torres.",
            estimatedDuration = "8 a 9 horas (ida y vuelta)",
            priceHintClp = "Reserva CONAF obligatoria"
        ),
        ChilePoi(
            id = "poi_lago_pehoe",
            name = "Mirador Cuernos y Lago Pehoé",
            destinationId = "torres_paine",
            destinationName = "Torres del Paine",
            category = PoiCategory.ATRACTIVO,
            latitude = -51.0736,
            longitude = -73.0306,
            description = "Vista postal hacia los Cuernos del Paine y el lago de aguas color turquesa.",
            estimatedDuration = "2 horas",
            priceHintClp = "Incluido en pase parque"
        ),
        ChilePoi(
            id = "poi_huerquehue",
            name = "Parque Nacional Huerquehue",
            destinationId = "pucon",
            destinationName = "Pucón y Villarrica",
            category = PoiCategory.EXCURSION,
            latitude = -39.1536,
            longitude = -71.7164,
            description = "Sendero Los Lagos entre bosques milenarios de araucarias y cascadas cordilleranas.",
            estimatedDuration = "5 horas",
            priceHintClp = "Entrada CONAF ~$6.500 CLP"
        )
    )

    val rewards = listOf(
        RewardBenefit(
            id = "rew_1",
            title = "Guía Offline de Parques Nacionales",
            description = "Desbloquea fichas prácticas de preparación y seguridad para parques de Chile.",
            requiredPoints = 100,
            badgeIconName = "explore"
        ),
        RewardBenefit(
            id = "rew_2",
            title = "Insignia Rutero Austral",
            description = "Distintivo especial en tu pasaporte y perfil viajero al sumar 300 puntos.",
            requiredPoints = 300,
            badgeIconName = "award"
        ),
        RewardBenefit(
            id = "rew_3",
            title = "Embajador Chile 360°",
            description = "Nivel máximo de reconocimiento comunitario tras explorar 4 o más destinos.",
            requiredPoints = 600,
            badgeIconName = "trophy"
        )
    )

    val travelerTips = listOf(
        "Emergencias en Chile: Ambulancia 131 · Bomberos 132 · Carabineros 133 · Socorro Andino 136.",
        "Parques Nacionales (CONAF): Reserva tus entradas con anticipación en pasesparques.cl para Torres del Paine y parques de alta demanda.",
        "Moneda y pagos: La moneda oficial es el Peso Chileno (CLP). Tarjetas de débito/crédito funcionan ampliamente en ciudades, pero lleva efectivo en localidades rurales o ferias.",
        "Clima de norte a sur: En Atacama usa protección solar y capas para la amplitud térmica; en Patagonia lleva tercera capa impermeable y cortaviento todo el año."
    )

    fun levelForPoints(points: Long): String = when {
        points >= 600 -> "Embajador Chile 360°"
        points >= 300 -> "Rastreador Austral"
        points >= 150 -> "Viajero Cordillera"
        else -> "Explorador Inicial"
    }

    fun formatClp(amount: Long): String {
        val str = amount.coerceAtLeast(0L).toString()
        val grouped = str.reversed().chunked(3).joinToString(".").reversed()
        return "$$grouped CLP"
    }
}
