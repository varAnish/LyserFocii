package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class TimerMode(val displayName: String, val subtitle: String) {
    POMODORO("Pomodoro", "Structured work & rest cycles"),
    DEEP_WORK("Deep Work", "Uninterrupted custom countdown"),
    STOPWATCH("Stopwatch", "Open-ended count-up flow")
}

enum class SessionPhase {
    FOCUS,
    BREAK
}

enum class GlassThemeId(
    val id: String,
    val title: String,
    val subtitle: String,
    val priceCoins: Int,
    val previewColor: Color
) {
    BOTANICAL("botanical", "Botanical Jade", "Starter adaptive sage & emerald glass", 0, Color(0xFF146C43)),
    AURORA_TEAL("aurora_teal", "Aurora Glacial", "Cool bioluminescent cyan-teal refraction", 160, Color(0xFF0F766E)),
    SUNLIT_AMBER("sunlit_amber", "Sunlit Conservatory", "Warm golden-hour honey & amber glass", 220, Color(0xFFD97706)),
    ROSE_QUARTZ("rose_quartz", "Rose Quartz Dew", "Blushing sakura petal & rose glass mist", 260, Color(0xFFBE185D)),
    TWILIGHT_AMETHYST("twilight_amethyst", "Twilight Orchid", "Nocturnal violet & luminous mist", 300, Color(0xFF7C3AED)),
    OCEANIC_SAPPHIRE("oceanic_sapphire", "Abyssal Sapphire", "Deep coastal cobalt & seafoam glass", 340, Color(0xFF0369A1)),
    CRIMSON_MAPLE("crimson_maple", "Autumn Ember", "Warm copper leaf & burnt sienna glass", 380, Color(0xFFC2410C)),
    SOLAR_OBSIDIAN("solar_obsidian", "Gilded Obsidian", "Luminous gold-rimmed scholar edition", 500, Color(0xFFCA8A04));

    companion object {
        fun fromId(id: String): GlassThemeId = entries.firstOrNull { it.id == id } ?: BOTANICAL
    }
}

enum class SoundscapeId(
    val id: String,
    val title: String,
    val description: String,
    val priceCoins: Int
) {
    NONE("none", "Silence", "Pure quiet focus", 0),
    RAIN("rain", "Glasshouse Rain", "Gentle rainfall on conservatory glass", 0),
    WHITE_NOISE("white_noise", "Warm White Noise", "Smooth pink-filtered static veil", 0),
    OCEAN_WAVES("ocean_waves", "Tidal Surf", "Rhythmic coastal swells rolling ashore", 80),
    LOFI_BEATS("lofi", "Lo-Fi Study Pulse", "Soft 72 BPM mellow Rhodes pulse", 100),
    FOREST_WIND("forest_wind", "Alpine Wind", "Rustling pine breeze across sunlit ridges", 120),
    CAFE("cafe", "Midnight Cafe", "Soft ambient warmth & distant murmur", 150),
    THUNDERSTORM("thunderstorm", "Distant Monsoon", "Steady rain with low rolling thunder", 180),
    SOLFEGGIO_DRONE("solfeggio_drone", "432Hz Deep Drone", "Warm harmonic resonance for deep flow", 220);

    companion object {
        fun fromId(id: String): SoundscapeId = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class CanopyStyle {
    OAK,
    BLOSSOM,
    CONIFER,
    FERN,
    BAMBOO,
    GINKGO,
    CACTUS,
    WILLOW,
    FUNGI,
    CRYSTAL,
    CELESTIAL
}

data class PlantSpecies(
    val id: String,
    val name: String,
    val botanicalName: String,
    val description: String,
    val priceCoins: Int,
    val trunkColor: Color,
    val canopyPrimary: Color,
    val canopySecondary: Color,
    val bloomColor: Color,
    val canopyStyle: CanopyStyle = CanopyStyle.OAK
)

object BotanicalCatalog {
    val species: List<PlantSpecies> = listOf(
        PlantSpecies(
            id = "emerald_oak",
            name = "Emerald Oak",
            botanicalName = "Quercus Viridis",
            description = "Resilient woodland canopy symbolizing steady daily focus.",
            priceCoins = 0,
            trunkColor = Color(0xFF6B4F3B),
            canopyPrimary = Color(0xFF15803D),
            canopySecondary = Color(0xFF4ADE80),
            bloomColor = Color(0xFFBBF7D0),
            canopyStyle = CanopyStyle.OAK
        ),
        PlantSpecies(
            id = "sakura_bonsai",
            name = "Sakura Bonsai",
            botanicalName = "Prunus Serrulata",
            description = "Sculpted blossom branches blooming with mindful rhythm.",
            priceCoins = 120,
            trunkColor = Color(0xFF5C4033),
            canopyPrimary = Color(0xFFEC4899),
            canopySecondary = Color(0xFFF9A8D4),
            bloomColor = Color(0xFFFCE7F3),
            canopyStyle = CanopyStyle.BLOSSOM
        ),
        PlantSpecies(
            id = "nordic_pine",
            name = "Nordic Pine",
            botanicalName = "Pinus Borealis",
            description = "Layered evergreen spire built for winter study marathons.",
            priceCoins = 160,
            trunkColor = Color(0xFF5D4037),
            canopyPrimary = Color(0xFF065F46),
            canopySecondary = Color(0xFF34D399),
            bloomColor = Color(0xFFD1FAE5),
            canopyStyle = CanopyStyle.CONIFER
        ),
        PlantSpecies(
            id = "bioluminescent_fern",
            name = "Lumen Fern",
            botanicalName = "Pteris Noctiluca",
            description = "Radiant forest fronds glowing softly through late-night coding.",
            priceCoins = 200,
            trunkColor = Color(0xFF115E59),
            canopyPrimary = Color(0xFF0D9488),
            canopySecondary = Color(0xFF2DD4BF),
            bloomColor = Color(0xFF99F6E4),
            canopyStyle = CanopyStyle.FERN
        ),
        PlantSpecies(
            id = "jade_bamboo",
            name = "Jade Bamboo",
            botanicalName = "Phyllostachys Viridis",
            description = "Hollow zen culms rising rapidly during distraction-free blocks.",
            priceCoins = 240,
            trunkColor = Color(0xFF4D7C0F),
            canopyPrimary = Color(0xFF65A30D),
            canopySecondary = Color(0xFFA3E635),
            bloomColor = Color(0xFFECFCCB),
            canopyStyle = CanopyStyle.BAMBOO
        ),
        PlantSpecies(
            id = "golden_ginkgo",
            name = "Golden Ginkgo",
            botanicalName = "Ginkgo Biloba",
            description = "Ancient fan-shaped golden leaves revered for clarity.",
            priceCoins = 280,
            trunkColor = Color(0xFF78552B),
            canopyPrimary = Color(0xFFD97706),
            canopySecondary = Color(0xFFFBBF24),
            bloomColor = Color(0xFFFEF08A),
            canopyStyle = CanopyStyle.GINKGO
        ),
        PlantSpecies(
            id = "desert_saguaro",
            name = "Starlight Cactus",
            botanicalName = "Carnegiea Noctis",
            description = "Stoic desert sentinel crowned with midnight desert blooms.",
            priceCoins = 320,
            trunkColor = Color(0xFF166534),
            canopyPrimary = Color(0xFF15803D),
            canopySecondary = Color(0xFF4ADE80),
            bloomColor = Color(0xFFFDA4AF),
            canopyStyle = CanopyStyle.CACTUS
        ),
        PlantSpecies(
            id = "moonlit_willow",
            name = "Moonlit Willow",
            botanicalName = "Salix Lunaris",
            description = "Cascading silver-blue fronds swaying in deep flow states.",
            priceCoins = 350,
            trunkColor = Color(0xFF475569),
            canopyPrimary = Color(0xFF0284C7),
            canopySecondary = Color(0xFF7DD3FC),
            bloomColor = Color(0xFFE0F2FE),
            canopyStyle = CanopyStyle.WILLOW
        ),
        PlantSpecies(
            id = "amber_maple",
            name = "Crimson Maple",
            botanicalName = "Acer Palmatum",
            description = "Fiery autumn crown celebrating crisp analytical breakthroughs.",
            priceCoins = 400,
            trunkColor = Color(0xFF573B2E),
            canopyPrimary = Color(0xFFDC2626),
            canopySecondary = Color(0xFFFB923C),
            bloomColor = Color(0xFFFED7AA),
            canopyStyle = CanopyStyle.OAK
        ),
        PlantSpecies(
            id = "galactic_mushroom",
            name = "Nebula Fungi",
            botanicalName = "Mycena Galactica",
            description = "Luminous forest cluster thriving in calm late-night hours.",
            priceCoins = 420,
            trunkColor = Color(0xFFE2E8F0),
            canopyPrimary = Color(0xFF4F46E5),
            canopySecondary = Color(0xFF818CF8),
            bloomColor = Color(0xFF67E8F9),
            canopyStyle = CanopyStyle.FUNGI
        ),
        PlantSpecies(
            id = "crystal_lotus",
            name = "Crystal Lotus",
            botanicalName = "Nelumbo Crystallina",
            description = "Rare glasshouse bloom unlocked by devoted scholars.",
            priceCoins = 450,
            trunkColor = Color(0xFF6D28D9),
            canopyPrimary = Color(0xFF8B5CF6),
            canopySecondary = Color(0xFFC4B5FD),
            bloomColor = Color(0xFFF5F3FF),
            canopyStyle = CanopyStyle.CRYSTAL
        ),
        PlantSpecies(
            id = "celestial_cedar",
            name = "Astral Cedar",
            botanicalName = "Cedrus Astralis",
            description = "Mythic starlit canopy symbolizing mastery of daily discipline.",
            priceCoins = 600,
            trunkColor = Color(0xFF4C1D95),
            canopyPrimary = Color(0xFF0EA5E9),
            canopySecondary = Color(0xFFFACC15),
            bloomColor = Color(0xFFFEF9C3),
            canopyStyle = CanopyStyle.CELESTIAL
        )
    )

    fun findSpecies(id: String): PlantSpecies =
        species.firstOrNull { it.id == id } ?: species.first()
}
