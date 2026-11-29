package com.example.data.model

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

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
    MIDNIGHT_CYBER("midnight_cyber", "Cyber Mint", "Crisp neon-jade & obsidian slate glass", 420, Color(0xFF10B981)),
    LAVENDER_MIST("lavender_mist", "Wisteria Dream", "Soft lavender blossom & luminous fog", 460, Color(0xFF9333EA)),
    SOLAR_OBSIDIAN("solar_obsidian", "Gilded Obsidian", "Luminous gold-rimmed scholar edition", 500, Color(0xFFCA8A04)),
    FOREST_MOSS("forest_moss", "Velvet Moss", "Deep lichen green & warm parchment glass", 540, Color(0xFF3F6212)),
    CELESTIAL_AURORA("celestial_aurora", "Boreal Prism", "Iridescent polar teal & astral violet", 680, Color(0xFF06B6D4));

    companion object {
        fun fromId(id: String): GlassThemeId = entries.firstOrNull { it.id == id } ?: BOTANICAL
    }
}

enum class SoundscapeId(
    val id: String,
    val title: String,
    val description: String,
    val priceCoins: Int,
    val isBinaural: Boolean = false
) {
    NONE("none", "Silence", "Pure quiet focus", 0),
    RAIN("rain", "Glasshouse Rain", "Gentle rainfall on conservatory glass", 0),
    WHITE_NOISE("white_noise", "Warm White Noise", "Smooth pink-filtered static veil", 0),
    OCEAN_WAVES("ocean_waves", "Tidal Surf", "Rhythmic coastal swells rolling ashore", 80),
    LOFI_BEATS("lofi", "Lo-Fi Study Pulse", "Soft 72 BPM mellow Rhodes pulse", 100),
    FOREST_WIND("forest_wind", "Alpine Wind", "Rustling pine breeze across sunlit ridges", 120),
    CAFE("cafe", "Midnight Cafe", "Soft ambient warmth & distant murmur", 150),
    THUNDERSTORM("thunderstorm", "Distant Monsoon", "Steady rain with low rolling thunder", 180),
    SOLFEGGIO_DRONE("solfeggio_drone", "432Hz Deep Drone", "Warm harmonic resonance for deep flow", 220),
    NIGHT_CRICKETS("night_crickets", "Summer Night Chorus", "Gentle evening crickets & warm meadow breeze", 240),
    ALPHA_BINAURAL("alpha_binaural", "Alpha Waves (10Hz)", "True stereo binaural beats for calm focus", 280, isBinaural = true),
    THETA_BINAURAL("theta_binaural", "Theta Flow (6Hz)", "True stereo binaural beats for deep intuition", 320, isBinaural = true),
    ZEN_SINGING_BOWL("zen_singing_bowl", "Tibetan Singing Bowl", "Resonant bronze overtones & mindful chimes", 340),
    GAMMA_BINAURAL("gamma_binaural", "Gamma Peak (40Hz)", "True stereo binaural pulse for high cognition", 400, isBinaural = true),
    SPACE_AMBIENT("space_ambient", "Orbital Drift", "Deep cosmic synth wash & stellar shimmer", 450);

    companion object {
        fun fromId(id: String): SoundscapeId = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class ProfileFrameId(
    val id: String,
    val title: String,
    val subtitle: String,
    val priceCoins: Int,
    val isAnimated: Boolean,
    val rarityLabel: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    NONE(
        id = "none",
        title = "Classic Glass",
        subtitle = "Minimalist frosted avatar rim",
        priceCoins = 0,
        isAnimated = false,
        rarityLabel = "Starter",
        primaryColor = Color(0xFF4ADE80),
        secondaryColor = Color(0xFF2DD4BF)
    ),
    BRONZE_LAUREL(
        id = "bronze_laurel",
        title = "Scholar's Bronze",
        subtitle = "Engraved antique bronze & amber crest",
        priceCoins = 420,
        isAnimated = false,
        rarityLabel = "Rare",
        primaryColor = Color(0xFFB45309),
        secondaryColor = Color(0xFFF59E0B)
    ),
    JADE_IMPERIAL(
        id = "jade_imperial",
        title = "Imperial Jade",
        subtitle = "Cut emerald prism with ivory bezel",
        priceCoins = 680,
        isAnimated = false,
        rarityLabel = "Rare",
        primaryColor = Color(0xFF059669),
        secondaryColor = Color(0xFFA7F3D0)
    ),
    OBSIDIAN_CROWN(
        id = "obsidian_crown",
        title = "Obsidian Sovereign",
        subtitle = "Volcanic matte glass with gilded filigree",
        priceCoins = 980,
        isAnimated = false,
        rarityLabel = "Epic",
        primaryColor = Color(0xFF334155),
        secondaryColor = Color(0xFFFACC15)
    ),
    SOLAR_HALO(
        id = "solar_halo",
        title = "Solar Corona",
        subtitle = "Orbiting golden sunflare halo",
        priceCoins = 1500,
        isAnimated = true,
        rarityLabel = "Mythic",
        primaryColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFFFEF08A)
    ),
    PRISM_AURORA(
        id = "prism_aurora",
        title = "Aurora Prism",
        subtitle = "Rotating polar spectrum light sweep",
        priceCoins = 2200,
        isAnimated = true,
        rarityLabel = "Mythic",
        primaryColor = Color(0xFF06B6D4),
        secondaryColor = Color(0xFFA855F7)
    ),
    CELESTIAL_NEBULA(
        id = "celestial_nebula",
        title = "Celestial Nebula",
        subtitle = "Pulsing starlight & twin cosmic rings",
        priceCoins = 3200,
        isAnimated = true,
        rarityLabel = "Legendary",
        primaryColor = Color(0xFF6366F1),
        secondaryColor = Color(0xFF38BDF8)
    ),
    ETERNAL_PHOENIX(
        id = "eternal_phoenix",
        title = "Astral Lotus Flame",
        subtitle = "Exclusive swirling crimson-gold corona",
        priceCoins = 4500,
        isAnimated = true,
        rarityLabel = "Exotic",
        primaryColor = Color(0xFFEC4899),
        secondaryColor = Color(0xFFFBBF24)
    );

    companion object {
        fun fromId(id: String): ProfileFrameId = entries.firstOrNull { it.id == id } ?: NONE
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
    CELESTIAL,
    ORCHID,
    PALM,
    BANYAN,
    AURORA_TREE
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
            id = "midnight_orchid",
            name = "Midnight Orchid",
            botanicalName = "Phalaenopsis Noctis",
            description = "Velvet violet petals thriving in peaceful night study.",
            priceCoins = 380,
            trunkColor = Color(0xFF166534),
            canopyPrimary = Color(0xFF7E22CE),
            canopySecondary = Color(0xFFD8B4FE),
            bloomColor = Color(0xFFFAF5FF),
            canopyStyle = CanopyStyle.ORCHID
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
            id = "azure_palm",
            name = "Azure Lagoon Palm",
            botanicalName = "Cocos Caeruleus",
            description = "Tropical coastal fronds swaying beside sunlit waves.",
            priceCoins = 440,
            trunkColor = Color(0xFF7C5A43),
            canopyPrimary = Color(0xFF0D9488),
            canopySecondary = Color(0xFF5EEAD4),
            bloomColor = Color(0xFFFEF08A),
            canopyStyle = CanopyStyle.PALM
        ),
        PlantSpecies(
            id = "crystal_lotus",
            name = "Crystal Lotus",
            botanicalName = "Nelumbo Crystallina",
            description = "Rare glasshouse bloom unlocked by devoted scholars.",
            priceCoins = 480,
            trunkColor = Color(0xFF6D28D9),
            canopyPrimary = Color(0xFF8B5CF6),
            canopySecondary = Color(0xFFC4B5FD),
            bloomColor = Color(0xFFF5F3FF),
            canopyStyle = CanopyStyle.CRYSTAL
        ),
        PlantSpecies(
            id = "helios_sunflower",
            name = "Helios Sunflower",
            botanicalName = "Helianthus Solis",
            description = "Radiant golden bloom tracking every focused hour.",
            priceCoins = 520,
            trunkColor = Color(0xFF3F6212),
            canopyPrimary = Color(0xFFEAB308),
            canopySecondary = Color(0xFFFDE047),
            bloomColor = Color(0xFF78350F),
            canopyStyle = CanopyStyle.ORCHID
        ),
        PlantSpecies(
            id = "sacred_banyan",
            name = "Sacred Banyan",
            botanicalName = "Ficus Aeterna",
            description = "Deep aerial roots anchoring centuries of scholarly wisdom.",
            priceCoins = 580,
            trunkColor = Color(0xFF573B2E),
            canopyPrimary = Color(0xFF166534),
            canopySecondary = Color(0xFF22C55E),
            bloomColor = Color(0xFFBBF7D0),
            canopyStyle = CanopyStyle.BANYAN
        ),
        PlantSpecies(
            id = "celestial_cedar",
            name = "Astral Cedar",
            botanicalName = "Cedrus Astralis",
            description = "Mythic starlit canopy symbolizing mastery of daily discipline.",
            priceCoins = 650,
            trunkColor = Color(0xFF4C1D95),
            canopyPrimary = Color(0xFF0EA5E9),
            canopySecondary = Color(0xFFFACC15),
            bloomColor = Color(0xFFFEF9C3),
            canopyStyle = CanopyStyle.CELESTIAL
        ),
        PlantSpecies(
            id = "aurora_worldtree",
            name = "Aurora Worldtree",
            botanicalName = "Yggdrasil Borealis",
            description = "Iridescent polar canopy shimmering with northern lights.",
            priceCoins = 900,
            trunkColor = Color(0xFF1E293B),
            canopyPrimary = Color(0xFF06B6D4),
            canopySecondary = Color(0xFFA855F7),
            bloomColor = Color(0xFFA7F3D0),
            canopyStyle = CanopyStyle.AURORA_TREE
        )
    )

    fun findSpecies(id: String): PlantSpecies =
        species.firstOrNull { it.id == id } ?: species.first()
}

sealed class DailyGiftReward {
    data class Coins(val amount: Int, val isJackpot: Boolean) : DailyGiftReward()
    data class UnlockedTheme(val theme: GlassThemeId) : DailyGiftReward()
    data class UnlockedSound(val sound: SoundscapeId) : DailyGiftReward()
}

object DailyGiftEngine {
    /**
     * Evaluates a daily gift drop using exact probabilities:
     * - 80% (roll 0..79): 20 coins
     * - 10% (roll 80..89): 100 coins
     * - 10% (roll 90..99): random unowned GlassThemeId or SoundscapeId
     *   (falls back to 100 bonus coins if all themes & sounds are already unlocked).
     */
    fun rollReward(
        unlockedThemeIds: Set<String>,
        unlockedSoundIds: Set<String>,
        rollPercent: Int = Random.nextInt(100),
        random: Random = Random.Default
    ): DailyGiftReward {
        val roll = rollPercent.coerceIn(0, 99)
        if (roll < 80) {
            return DailyGiftReward.Coins(amount = 20, isJackpot = false)
        }
        if (roll < 90) {
            return DailyGiftReward.Coins(amount = 100, isJackpot = true)
        }

        val unownedThemes = GlassThemeId.entries.filter { it.id !in unlockedThemeIds }
        val unownedSounds = SoundscapeId.entries.filter { it.priceCoins > 0 && it.id !in unlockedSoundIds }
        val poolCount = unownedThemes.size + unownedSounds.size
        if (poolCount == 0) {
            return DailyGiftReward.Coins(amount = 100, isJackpot = true)
        }

        val pick = random.nextInt(poolCount)
        return if (pick < unownedThemes.size) {
            DailyGiftReward.UnlockedTheme(unownedThemes[pick])
        } else {
            DailyGiftReward.UnlockedSound(unownedSounds[pick - unownedThemes.size])
        }
    }
}
