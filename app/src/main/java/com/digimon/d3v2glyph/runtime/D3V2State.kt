package com.digimon.d3v2glyph.runtime

import kotlin.random.Random

/**
 * D3 V2 state model grounded in obj_main_d3_v2.Create_0 and related battle/menu objects.
 */
data class D3V2State(
    var startSequencePending: Boolean = true,
    var notificationsEnabled: Boolean = true,
    var touchEnabled: Boolean = true,
    var shakeEnabled: Boolean = true,
    var soundEnabled: Boolean = true,
    var gridEnabled: Boolean = true,
    var scale: Int = 0,
    var vista: Int = 0,
    var enableLogs: Boolean = true,
    var distance: Int = 20,
    var steps: Int = 490,
    var dpower: Int = 0,
    var battles: Int = 0,
    var wins: Int = 0,
    var currentChar: Int = 0,
    var evoLevel: Int = 4,
    var defeat: Boolean = false,
    var battleStart: Boolean = false,
    var eventStart: Boolean = false,
    var lastEncounterIsBattle: Boolean = false,
    var autoBattle: Boolean = false,
    var isTowerDestroy: Boolean = false,
    var isHappy: Boolean = false,
    var totalPlaytime: Int = 0,
    var middleBossDefeat: Boolean = false,
    var currentMap: Int = 0,
    var currentArea: Int = 0,
    var areaStatus: IntArray = intArrayOf(1, 1, 1),
    var playerX: Int = 14,
    var playerY: Int = 4,
    var mapOrder: IntArray = seedMapOrder(),
    var currentMapOrder: IntArray = mapOrder.copyOf(),
    var digimonUnlocked: BooleanArray = BooleanArray(13) { true },
    var digimonParty: BooleanArray = BooleanArray(13) { true },
    var eggsUnlocked: BooleanArray = BooleanArray(11) { true },
    var eventPhase: String = "IDLE"
) {
    fun currentProfile(): D3V2CharacterProfile =
        D3V2_CHARACTERS[currentChar.coerceIn(0, D3V2_CHARACTERS.lastIndex)]

    fun currentEnemyPool(): IntArray =
        MAP_ENCOUNTERS[currentMap.coerceIn(0, MAP_ENCOUNTERS.lastIndex)]

    fun currentBossPair(): IntArray =
        BOSS_ENCOUNTERS[currentMap.coerceIn(0, BOSS_ENCOUNTERS.lastIndex)]

    companion object {
        fun seedMapOrder(random: Random = Random.Default): IntArray {
            val order = IntArray(8)
            order[4] = 6
            order[7] = 7
            val remainingMaps = mutableListOf(0, 1, 2, 3, 4, 5)
            val remainingPositions = listOf(0, 1, 2, 3, 5, 6)
            for (position in remainingPositions) {
                val index = random.nextInt(remainingMaps.size)
                order[position] = remainingMaps.removeAt(index)
            }
            return order
        }

        val MAP_ENCOUNTERS: Array<IntArray> = arrayOf(
            intArrayOf(0, 1, 2, 3, 4, 5),
            intArrayOf(6, 7, 8, 9, 10),
            intArrayOf(8, 11, 0, 12, 13, 14),
            intArrayOf(15, 16, 6, 9, 17, 18),
            intArrayOf(19, 20, 17, 21, 22, 13),
            intArrayOf(3, 23, 24, 25, 21, 26),
            intArrayOf(7, 21, 4, 22, 12, 27),
            intArrayOf(5, 13, 8, 17, 25, 3)
        )

        val BOSS_ENCOUNTERS: Array<IntArray> = arrayOf(
            intArrayOf(28, 29),
            intArrayOf(30, 31),
            intArrayOf(32, 33),
            intArrayOf(34, 35),
            intArrayOf(36, 37),
            intArrayOf(38, 39),
            intArrayOf(40, 41)
        )

        val D3V2_CHARACTERS: List<D3V2CharacterProfile> = listOf(
            D3V2CharacterProfile(
                name = "Veemon",
                spriteBase = "spr_vee",
                spriteSleep = "spr_vee_sleep",
                spriteWalk = "spr_vee_step",
                spriteDefeat = "spr_vee_defeat",
                spriteHappy = "spr_vee_happy",
                spriteAttack = "spr_vee_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_vee_attack", 3, 1),
                    D3V2EvoEntry("spr_exvee", 8, 3),
                    D3V2EvoEntry("spr_paildra", 11, 4),
                    D3V2EvoEntry("spr_imperialdra", 14, 5),
                    D3V2EvoEntry("spr_imperialdra_fm", 15, 6)
                ),
                armors = listOf(
                    D3V2ArmorEntry("spr_flamedra", 5, 3, 0),
                    D3V2ArmorEntry("spr_raidra", 7, 3, 1),
                    D3V2ArmorEntry("spr_magna", 14, 5, 9)
                ),
                compatibleEggs = listOf(0, 1, 9)
            ),
            D3V2CharacterProfile(
                name = "Hawkmon",
                spriteBase = "spr_hawk",
                spriteSleep = "spr_hawk_sleep",
                spriteWalk = "spr_hawk_step",
                spriteDefeat = "spr_hawk_defeat",
                spriteHappy = "spr_hawk_happy",
                spriteAttack = "spr_hawk_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_hawk_attack", 3, 1),
                    D3V2EvoEntry("spr_aquila", 7, 3),
                    D3V2EvoEntry("spr_silphy", 11, 4),
                    D3V2EvoEntry("spr_valkyri", 14, 5)
                ),
                armors = listOf(
                    D3V2ArmorEntry("spr_halse", 5, 3, 2),
                    D3V2ArmorEntry("spr_shuri", 7, 3, 3)
                ),
                compatibleEggs = listOf(2, 3)
            ),
            D3V2CharacterProfile(
                name = "Armadillomon",
                spriteBase = "spr_armadillo",
                spriteSleep = "spr_armadillo_sleep",
                spriteWalk = "spr_armadillo_step",
                spriteDefeat = "spr_armadillo_defeat",
                spriteHappy = "spr_armadillo_happy",
                spriteAttack = "spr_armadillo_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_armadillo_attack", 3, 1),
                    D3V2EvoEntry("spr_ankilo", 9, 3),
                    D3V2EvoEntry("spr_shakkou", 11, 4),
                    D3V2EvoEntry("spr_vike", 14, 5)
                ),
                armors = listOf(
                    D3V2ArmorEntry("spr_dig", 6, 3, 4),
                    D3V2ArmorEntry("spr_submari", 7, 3, 5)
                ),
                compatibleEggs = listOf(4, 5)
            ),
            D3V2CharacterProfile(
                name = "Patamon",
                spriteBase = "spr_pata",
                spriteSleep = "spr_pata_sleep",
                spriteWalk = "spr_pata_step",
                spriteDefeat = "spr_pata_defeat",
                spriteHappy = "spr_pata_happy",
                spriteAttack = "spr_pata_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_pata_attack", 3, 1),
                    D3V2EvoEntry("spr_ange", 7, 3),
                    D3V2EvoEntry("spr_magnaange", 11, 4),
                    D3V2EvoEntry("spr_seraphi", 14, 5)
                ),
                armors = listOf(D3V2ArmorEntry("spr_pegasus", 7, 3, 6)),
                compatibleEggs = listOf(6)
            ),
            D3V2CharacterProfile(
                name = "Gatomon",
                spriteBase = "spr_gato",
                spriteSleep = "spr_gato_sleep",
                spriteWalk = "spr_gato_step",
                spriteDefeat = "spr_gato_defeat",
                spriteHappy = "spr_gato_happy",
                spriteAttack = "spr_gato_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_gato_attack", 3, 1),
                    D3V2EvoEntry("spr_gato_c", 8, 3),
                    D3V2EvoEntry("spr_angewo", 11, 4),
                    D3V2EvoEntry("spr_magnadra", 14, 5)
                ),
                armors = listOf(D3V2ArmorEntry("spr_neferti", 7, 3, 7)),
                compatibleEggs = listOf(7)
            ),
            D3V2CharacterProfile(
                name = "Wormmon",
                spriteBase = "spr_worm",
                spriteSleep = "spr_worm_sleep",
                spriteWalk = "spr_worm_step",
                spriteDefeat = "spr_worm_defeat",
                spriteHappy = "spr_worm_happy",
                spriteAttack = "spr_worm_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_worm_attack", 3, 1),
                    D3V2EvoEntry("spr_sting", 7, 3),
                    D3V2EvoEntry("spr_dinobe", 11, 4),
                    D3V2EvoEntry("spr_grankuwaga", 14, 5)
                ),
                armors = listOf(D3V2ArmorEntry("spr_puchiemon", 5, 3, 8)),
                compatibleEggs = listOf(8)
            ),
            D3V2CharacterProfile(
                name = "Agumon",
                spriteBase = "spr_agu",
                spriteSleep = "spr_agu_sleep",
                spriteWalk = "spr_agu_step",
                spriteDefeat = "spr_agu_defeat",
                spriteHappy = "spr_agu_happy",
                spriteAttack = "spr_agu_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_agu_attack", 3, 1),
                    D3V2EvoEntry("spr_grey", 8, 3),
                    D3V2EvoEntry("spr_metalgrey", 11, 4),
                    D3V2EvoEntry("spr_wargrey", 14, 5),
                    D3V2EvoEntry("spr_omni", 15, 6)
                ),
                compatibleEggs = emptyList()
            ),
            D3V2CharacterProfile(
                name = "Gabumon",
                spriteBase = "spr_gabu",
                spriteSleep = "spr_gabu_sleep",
                spriteWalk = "spr_gabu_step",
                spriteDefeat = "spr_gabu_defeat",
                spriteHappy = "spr_gabu_happy",
                spriteAttack = "spr_gabu_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_gabu_attack", 3, 1),
                    D3V2EvoEntry("spr_garuru", 7, 3),
                    D3V2EvoEntry("spr_weregaruru", 11, 4),
                    D3V2EvoEntry("spr_metalgaruru", 14, 5),
                    D3V2EvoEntry("spr_omni", 15, 6)
                ),
                compatibleEggs = emptyList()
            ),
            D3V2CharacterProfile(
                name = "Biyomon",
                spriteBase = "spr_biyo",
                spriteSleep = "spr_biyo_sleep",
                spriteWalk = "spr_biyo_step",
                spriteDefeat = "spr_biyo_defeat",
                spriteHappy = "spr_biyo_happy",
                spriteAttack = "spr_biyo_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_biyo_attack", 3, 1),
                    D3V2EvoEntry("spr_birdra", 8, 3),
                    D3V2EvoEntry("spr_garuda", 11, 4)
                ),
                compatibleEggs = emptyList()
            ),
            D3V2CharacterProfile(
                name = "Palmon",
                spriteBase = "spr_pal",
                spriteSleep = "spr_pal_sleep",
                spriteWalk = "spr_pal_step",
                spriteDefeat = "spr_pal_defeat",
                spriteHappy = "spr_pal_happy",
                spriteAttack = "spr_pal_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_pal_attack", 3, 1),
                    D3V2EvoEntry("spr_toge", 8, 3),
                    D3V2EvoEntry("spr_lily", 11, 4)
                ),
                compatibleEggs = emptyList()
            ),
            D3V2CharacterProfile(
                name = "Tentomon",
                spriteBase = "spr_tento",
                spriteSleep = "spr_tento_sleep",
                spriteWalk = "spr_tento_step",
                spriteDefeat = "spr_tento_defeat",
                spriteHappy = "spr_tento_happy",
                spriteAttack = "spr_tento_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_tento_attack", 3, 1),
                    D3V2EvoEntry("spr_kabuteri", 8, 3),
                    D3V2EvoEntry("spr_megakabuteri", 11, 4)
                ),
                compatibleEggs = emptyList()
            ),
            D3V2CharacterProfile(
                name = "Gomamon",
                spriteBase = "spr_goma",
                spriteSleep = "spr_goma_sleep",
                spriteWalk = "spr_goma_step",
                spriteDefeat = "spr_goma_defeat",
                spriteHappy = "spr_goma_happy",
                spriteAttack = "spr_goma_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_goma_attack", 3, 1),
                    D3V2EvoEntry("spr_ikaku", 8, 3),
                    D3V2EvoEntry("spr_zudo", 11, 4)
                ),
                compatibleEggs = emptyList()
            ),
            D3V2CharacterProfile(
                name = "Terriermon",
                spriteBase = "spr_terrier",
                spriteSleep = "spr_terrier_sleep",
                spriteWalk = "spr_terrier_step",
                spriteDefeat = "spr_terrier_defeat",
                spriteHappy = "spr_terrier_happy",
                spriteAttack = "spr_terrier_attack",
                evolutions = listOf(
                    D3V2EvoEntry("spr_terrier_attack", 3, 1),
                    D3V2EvoEntry("spr_gargo", 9, 3)
                ),
                armors = listOf(D3V2ArmorEntry("spr_rapid_gold", 14, 5, 10)),
                compatibleEggs = listOf(10)
            )
        )

        val D3V2_ENEMIES: List<D3V2EnemyProfile> = listOf(
            D3V2EnemyProfile("Revolmon", "spr_revolmon", 4, 2),
            D3V2EnemyProfile("ToyAgumon", "spr_toyagumon", 3, 1),
            D3V2EnemyProfile("Kuwagamon", "spr_kuwagamon", 3, 2),
            D3V2EnemyProfile("Gorillamon", "spr_gorillamon", 7, 3),
            D3V2EnemyProfile("Minotaurmon", "spr_minotaurmon", 11, 3),
            D3V2EnemyProfile("Meramon", "spr_meramon", 8, 4),
            D3V2EnemyProfile("Tankmon", "spr_tankmon", 5, 2),
            D3V2EnemyProfile("Kokuwamon", "spr_kokuwamon", 3, 2),
            D3V2EnemyProfile("Thundermon", "spr_thundermon", 10, 3),
            D3V2EnemyProfile("Woodmon", "spr_woodmon", 8, 3),
            D3V2EnemyProfile("Deltamon", "spr_deltamon", 6, 4),
            D3V2EnemyProfile("Gizamon", "spr_gizamon", 2, 1),
            D3V2EnemyProfile("Yunimon", "spr_yunimon", 3, 2),
            D3V2EnemyProfile("Gokimon", "spr_gokimon", 7, 3),
            D3V2EnemyProfile("Megadramon", "spr_megadramon", 8, 4),
            D3V2EnemyProfile("Vigiemon", "spr_vegimon", 5, 1),
            D3V2EnemyProfile("Mushmon", "spr_mushmon", 2, 1),
            D3V2EnemyProfile("Dokugumon", "spr_dokugumon", 3, 4),
            D3V2EnemyProfile("Jyureimon", "spr_jyureimon", 7, 4),
            D3V2EnemyProfile("Kunemon", "spr_kunemon", 3, 1),
            D3V2EnemyProfile("Vegimon", "spr_vegimon", 5, 1),
            D3V2EnemyProfile("Igamon", "spr_ninjamon", 5, 2),
            D3V2EnemyProfile("Snimon", "spr_snimon", 5, 3),
            D3V2EnemyProfile("Coelamon", "spr_coelmon", 3, 2),
            D3V2EnemyProfile("Ganimon", "spr_ganimon", 3, 1),
            D3V2EnemyProfile("Gesomon", "spr_gesomon", 11, 3),
            D3V2EnemyProfile("MarineDevimon", "spr_marinedevimon", 8, 4),
            D3V2EnemyProfile("Mammon", "spr_mammon", 6, 4),
            D3V2EnemyProfile("MetalGreymon", "spr_metalgrey", 11, 4),
            D3V2EnemyProfile("Deathmon", "spr_ghoulmon", 12, 4),
            D3V2EnemyProfile("WereGarurumon", "spr_weregaruru", 11, 4),
            D3V2EnemyProfile("Creepymon", "spr_daemon", 8, 5),
            D3V2EnemyProfile("Garudamon", "spr_garuda", 11, 4),
            D3V2EnemyProfile("Parrotmon", "spr_eaglemon", 10, 4),
            D3V2EnemyProfile("Lillymon", "spr_lily", 11, 4),
            D3V2EnemyProfile("MetalTyranomon", "spr_metaltyrannomon", 10, 4),
            D3V2EnemyProfile("MegaKabuterimon", "spr_megakabuteri", 11, 4),
            D3V2EnemyProfile("Quimeramon", "spr_kimeramon", 8, 5),
            D3V2EnemyProfile("Zudomon", "spr_zudo", 11, 4),
            D3V2EnemyProfile("Ebemon", "spr_ebemon", 12, 4),
            D3V2EnemyProfile("Wendimon", "spr_wendimon", 8, 4),
            D3V2EnemyProfile("Andiramon", "spr_andiramon", 12, 4),
            D3V2EnemyProfile("CherubimonVice", "spr_cherubimon_vice", 14, 5),
            D3V2EnemyProfile("Arukerimon", "spr_arukerimon", 10, 5),
            D3V2EnemyProfile("Mummymon", "spr_mummymon", 14, 4),
            D3V2EnemyProfile("BlackWarGreymon", "spr_blackwargreymon_v2", 12, 5),
            D3V2EnemyProfile("Kuramon", "spr_kuramon", 3, 1),
            D3V2EnemyProfile("Tsumemon", "spr_tsumemon", 5, 2),
            D3V2EnemyProfile("Keramon", "spr_keramon", 7, 3),
            D3V2EnemyProfile("Chrysalimon", "spr_chrysalimon", 12, 4),
            D3V2EnemyProfile("Infermon", "spr_infermon", 14, 5),
            D3V2EnemyProfile("Diaboromon", "spr_diaboromon", 15, 6)
        )
    }
}

data class D3V2CharacterProfile(
    val name: String,
    val spriteBase: String,
    val spriteSleep: String,
    val spriteWalk: String,
    val spriteDefeat: String,
    val spriteHappy: String,
    val spriteAttack: String,
    val evolutions: List<D3V2EvoEntry>,
    val armors: List<D3V2ArmorEntry> = emptyList(),
    val compatibleEggs: List<Int>
) {
    fun detailSprites(): List<String> {
        val chain = mutableListOf(spriteBase)
        armors.forEach { chain += it.sprite }
        evolutions.drop(1).forEach { chain += it.sprite }
        return chain.distinct().take(5)
    }

    fun battleSpriteForLevel(level: Int): String {
        if (level <= 0) return spriteAttack
        if (level == 1 && armors.isNotEmpty()) return armors.first().sprite
        return evolutions.getOrElse(level) { evolutions.last() }.sprite
    }

    fun hpForLevel(level: Int): Int {
        if (level <= 0) return evolutions.firstOrNull()?.hp ?: 3
        if (level == 1 && armors.isNotEmpty()) return armors.first().hp
        return evolutions.getOrElse(level) { evolutions.last() }.hp
    }
}

data class D3V2EvoEntry(
    val sprite: String,
    val hp: Int,
    val attack: Int
)

data class D3V2ArmorEntry(
    val sprite: String,
    val hp: Int,
    val attack: Int,
    val eggIndex: Int
)

data class D3V2EnemyProfile(
    val name: String,
    val sprite: String,
    val hp: Int,
    val attack: Int
)

data class D3V2Encounter(
    val type: String,
    val distance: Int,
    val steps: Int,
    val energy: Int,
    val area: Int = 0
)
