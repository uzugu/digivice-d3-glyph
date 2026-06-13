package com.digimon.d3v2glyph.runtime

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import com.digimon.d3v2glyph.input.GlyphButton
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * D3 V2 runtime grounded in the recovered D3 object flow.
 *
 * First faithful milestone:
 * - boot -> idle
 * - char/menu/stats/map/viewer flow
 * - recovered step progression and encounter triggering
 * - battle alert/start/menu entry using real encounter pools
 *
 * Deeper systems such as map completion, event objects, and full battle object fidelity
 * still build on top of this state machine.
 */
class D3V2PreviewRuntime(context: Context) {
    companion object {
        private val STEP_MULTIPLIERS = intArrayOf(1, 3, 5, 10, 25, 50)
        private const val AUTO_WALK_INTERVAL_FRAMES = 18
        private const val STEP_POSE_MS = 420L
        private const val BOOT_STAGE_0_FRAMES = 18
        private const val BOOT_STAGE_1_FRAMES = 20
    }

    private val saveRepository = D3V2SaveRepository(context)
    private val spriteLibrary = D3V2SpriteLibrary(context)
    private val renderer = ExactD3V2Renderer(spriteLibrary)
    private val audio = D3V2AudioManager(context)
    private val state = saveRepository.load() ?: D3V2State()

    private var frameCounter = 0
    private var _currentScreen = if (state.startSequencePending) "BOOT" else "IDLE"

    private var bootStage = 0
    private var bootFrame = 0
    private var bootVisible = true
    private var bootSlideX = 8

    private var menuIndex = 0
    private var statusPage = 0
    private var statusMode = 0
    private var statusDetailPage = 0
    private var statusBarFrame = 0

    private var viewerIndex = state.currentChar
    private var viewerEggIndex = 0
    private var evoMenuIndex = 0
    private var evoStatHp = 0
    private var evoStatAttack = 0
    private var helperText = ""

    private var mapTargetDistance = state.distance
    private var mapBlinkVisible = true
    private var mapPreviewArea = state.currentMap
    private var completedAreas = state.areaStatus.copyOf()

    private var autoWalkEnabled = false
    private var stepMultiplierIndex = 0
    private var stepActive = false
    private var stepPoseEndsAtMs = 0L
    private var happy = state.isHappy
    private var happyAnimation = false
    private var defeat = state.defeat
    private var battlePending = false
    private var lastEncounterType = "none"
    private var lastEncounter: D3V2Encounter? = null

    private var battleEnemyId = 0
    private var battleEnemyName = "Revolmon"
    private var battleBoss = false
    private var battleMineHp = state.currentProfile().hpForLevel(0)
    private var battleEnemyHp = 4
    private var battleCurrentEvo = 0
    private var battleTurn = 0
    private var battlePhase = "IDLE"
    private var battlePhaseTicks = 0
    private var battleMenuIndex = 0
    private var battlePushPress = 0
    private var battleEvoCharge = 0
    private var battleSwapIndex = 0
    private var battleEvoSuccess = false
    private var battleResultText = ""
    private var battleReadyGoFrame = 0
    private var battleEvoMenu = 0
    private var battleEvoPosY = 0
    private var battleEvoAnimation = false
    private var battleFinishEvo = 0
    private var battleFinishFilter = false
    private var battleFinishSlideX = 0
    private var battleResultAnimation = false
    private var battleAttackTurn = 0
    private var battleAttackPosX = 0
    private var battleAttackAnimation = false

    private var eventPhase = "IDLE"
    private var eventSubtype = ""
    private var eventMenu = 0
    private var eventPresses = 0
    private var eventPos = 8
    private var eventHappy = false
    private var eventAnim = true
    private var eventCurrentRecoverIndex = 0
    private var eventPush = 0
    private var eventSelList = intArrayOf(0, 0, 0, 0)
    private var eventSelPrices = 0
    private var eventCurrentMenu = 0
    private var eventBuyCardMenu = -1
    private var eventEnergy = 10
    private var eventCurrentEvoCard = 0

    private var slotRoll1 = 0
    private var slotRoll2 = 0
    private var slotPhase = "IDLE"
    private var slotStop1 = false
    private var slotStop2 = false
    private var slotCounter1 = 0
    private var slotCounter2 = 0
    private var slotAnimation = false
    private var slotResultDistance = 0
    private var slotResultApplied = false
    private var slotEggReward = false

    private var buttonA = false
    private var buttonB = false
    private var buttonC = false
    private var lastAction = "IDLE"
    private var lastActionAtMs = 0L
    private var pendingSave = false

    fun onButtonDown(button: GlyphButton) {
        when (button) {
            GlyphButton.A -> buttonA = true
            GlyphButton.B -> buttonB = true
            GlyphButton.C -> buttonC = true
        }
        lastAction = "${button.name} DOWN"
        lastActionAtMs = SystemClock.elapsedRealtime()
        handleButtonPress(button)
    }

    fun onButtonUp(button: GlyphButton) {
        when (button) {
            GlyphButton.A -> buttonA = false
            GlyphButton.B -> buttonB = false
            GlyphButton.C -> buttonC = false
        }
        lastAction = "${button.name} UP"
        lastActionAtMs = SystemClock.elapsedRealtime()
    }

    fun triggerStep() {
        repeat(STEP_MULTIPLIERS[stepMultiplierIndex]) { applySingleStep() }
        markDirty()
    }

    fun setChar(index: Int) {
        state.currentChar = index.coerceIn(0, D3V2State.D3V2_CHARACTERS.lastIndex)
        viewerIndex = state.currentChar
        markDirty()
    }

    fun setEvoLevel(level: Int) {
        state.evoLevel = level.coerceIn(0, 4)
        markDirty()
    }

    fun reset() {
        val fresh = D3V2State()
        copyStateFrom(fresh)
        _currentScreen = "BOOT"
        bootStage = 0
        bootFrame = 0
        battlePhase = "IDLE"
        lastEncounter = null
        lastEncounterType = "none"
        markDirty()
    }

    fun toggleAutoWalk(): Boolean {
        autoWalkEnabled = !autoWalkEnabled
        return autoWalkEnabled
    }

    fun toggleSound(): Boolean {
        state.soundEnabled = !state.soundEnabled
        markDirty()
        return state.soundEnabled
    }

    fun cycleStepMultiplier(): Int {
        stepMultiplierIndex = (stepMultiplierIndex + 1) % STEP_MULTIPLIERS.size
        return STEP_MULTIPLIERS[stepMultiplierIndex]
    }

    fun triggerRawSteps(count: Int) {
        repeat(max(0, count)) { applySingleStep() }
        markDirty()
    }

    fun isAutoWalkEnabled(): Boolean = autoWalkEnabled
    fun isSoundEnabled(): Boolean = state.soundEnabled
    fun currentStepMultiplier(): Int = STEP_MULTIPLIERS[stepMultiplierIndex]

    fun getSnapshot(): D3V2PhoneVisualSnapshot = buildSnapshot()

    fun renderFrame(): Bitmap {
        frameCounter++
        advanceFrame(SystemClock.elapsedRealtime())
        flushSaveIfNeeded()
        return renderer.renderContent(buildSnapshot(), frameCounter)
    }

    private fun handleButtonPress(button: GlyphButton) {
        when (_currentScreen) {
            "BOOT" -> {
                if (button == GlyphButton.A) {
                    bootStage = 1
                    bootFrame = 0
                }
            }

            "IDLE" -> when (button) {
                GlyphButton.A -> {
                    if (state.defeat) {
                        state.defeat = false
                        defeat = false
                        state.isHappy = true
                        happy = true
                        happyAnimation = true
                        play(D3V2AudioManager.Cue.HAPPY)
                        markDirty()
                    }
                }

                GlyphButton.B -> {
                    _currentScreen = "MENU"
                    menuIndex = 0
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    _currentScreen = "STATUS"
                    statusPage = 0
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "MENU" -> when (button) {
                GlyphButton.A -> handleMenuSelect()
                GlyphButton.B -> {
                    menuIndex = (menuIndex + 1) % 6
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    menuIndex = (menuIndex - 1 + 6) % 6
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "STATUS" -> when (button) {
                GlyphButton.A -> {
                    _currentScreen = "STATUS_DETAIL"
                    statusDetailPage = 0
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.B -> {
                    statusPage = (statusPage + 1) % 4
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    _currentScreen = "MENU"
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "STATUS_DETAIL" -> when (button) {
                GlyphButton.A -> {
                    _currentScreen = "STATUS"
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.B -> {
                    statusDetailPage = (statusDetailPage + 1) % state.currentProfile().detailSprites().size.coerceAtLeast(1)
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    statusDetailPage = (statusDetailPage - 1 + state.currentProfile().detailSprites().size.coerceAtLeast(1)) %
                        state.currentProfile().detailSprites().size.coerceAtLeast(1)
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "CHARS" -> when (button) {
                GlyphButton.A -> {
                    _currentScreen = "EVO_MENU"
                    evoMenuIndex = 0
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.B -> {
                    cycleParty(1)
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    _currentScreen = "MENU"
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "EGGS" -> when (button) {
                GlyphButton.A -> {
                    val profile = state.currentProfile()
                    val armorSprite = profile.compatibleEggs
                        .mapNotNull { eggIndex -> profile.armors.firstOrNull { it.eggIndex == eggIndex } }
                        .getOrNull(viewerEggIndex)
                    if (armorSprite != null && state.eggsUnlocked.getOrElse(armorSprite.eggIndex) { false }) {
                        evoStatHp = armorSprite.hp
                        evoStatAttack = armorSprite.attack
                        _currentScreen = "EVO_STATS"
                        helperText = "ARMOR"
                        play(D3V2AudioManager.Cue.SELECT)
                    } else {
                        play(D3V2AudioManager.Cue.CANCEL)
                    }
                }

                GlyphButton.B -> {
                    val eggs = state.currentProfile().compatibleEggs
                    if (eggs.isNotEmpty()) {
                        viewerEggIndex = (viewerEggIndex + 1) % eggs.size
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                }

                GlyphButton.C -> {
                    _currentScreen = "MENU"
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "EVO_MENU" -> when (button) {
                GlyphButton.A -> {
                    if (evoMenuIndex == 0) {
                        val profile = state.currentProfile()
                        if (profile.compatibleEggs.isNotEmpty()) {
                            _currentScreen = "EVO_EGG"
                            viewerEggIndex = 0
                            play(D3V2AudioManager.Cue.SELECT)
                        } else {
                            play(D3V2AudioManager.Cue.CANCEL)
                        }
                    } else {
                        _currentScreen = "EVO_CHAR"
                        statusDetailPage = 0
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                }

                GlyphButton.B -> {
                    evoMenuIndex = if (evoMenuIndex == 0) 1 else 0
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    _currentScreen = "CHARS"
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "EVO_CHAR" -> when (button) {
                GlyphButton.A -> {
                    val evolutions = state.currentProfile().evolutions
                    val selected = evolutions.getOrNull(statusDetailPage)
                    if (selected != null) {
                        evoStatHp = selected.hp
                        evoStatAttack = selected.attack
                        _currentScreen = "EVO_STATS"
                        helperText = "DIGI"
                        play(D3V2AudioManager.Cue.SELECT)
                    } else {
                        play(D3V2AudioManager.Cue.CANCEL)
                    }
                }

                GlyphButton.B -> {
                    val maxAllowed = min(state.evoLevel, state.currentProfile().evolutions.lastIndex)
                    statusDetailPage += 1
                    if (statusDetailPage > maxAllowed) statusDetailPage = 0
                    play(if (state.evoLevel == 0) D3V2AudioManager.Cue.CANCEL else D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    _currentScreen = "EVO_MENU"
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "EVO_EGG" -> when (button) {
                GlyphButton.A -> {
                    val profile = state.currentProfile()
                    val armor = profile.compatibleEggs
                        .mapNotNull { eggIndex -> profile.armors.firstOrNull { it.eggIndex == eggIndex } }
                        .getOrNull(viewerEggIndex)
                    if (armor != null && state.eggsUnlocked.getOrElse(armor.eggIndex) { false }) {
                        evoStatHp = armor.hp
                        evoStatAttack = armor.attack
                        _currentScreen = "EVO_STATS"
                        helperText = "ARMOR"
                        play(D3V2AudioManager.Cue.SELECT)
                    } else {
                        play(D3V2AudioManager.Cue.CANCEL)
                    }
                }

                GlyphButton.B -> {
                    val eggCount = state.currentProfile().compatibleEggs.size
                    if (eggCount <= 1) {
                        play(D3V2AudioManager.Cue.CANCEL)
                    } else {
                        viewerEggIndex = (viewerEggIndex + 1) % eggCount
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                }

                GlyphButton.C -> {
                    _currentScreen = "EVO_MENU"
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "EVO_STATS" -> when (button) {
                GlyphButton.A, GlyphButton.C -> {
                    _currentScreen = if (helperText == "ARMOR") "EVO_EGG" else "EVO_CHAR"
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.B -> play(D3V2AudioManager.Cue.CANCEL)
            }

            "MAP" -> when (button) {
                GlyphButton.A -> {
                    _currentScreen = "MENU"
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.B -> {
                    mapPreviewArea = (mapPreviewArea + 1) % D3V2State.MAP_ENCOUNTERS.size
                    play(D3V2AudioManager.Cue.SELECT)
                }

                GlyphButton.C -> {
                    mapPreviewArea = (mapPreviewArea - 1 + D3V2State.MAP_ENCOUNTERS.size) % D3V2State.MAP_ENCOUNTERS.size
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "SLOT" -> when (button) {
                GlyphButton.A -> handleSlotConfirm()
                GlyphButton.B -> Unit
                GlyphButton.C -> {
                    if (!slotResultApplied && !slotStop1 && !slotStop2) {
                        _currentScreen = "MENU"
                        play(D3V2AudioManager.Cue.CANCEL)
                    }
                }
            }

            "SLOT_RESULT" -> when (button) {
                GlyphButton.A, GlyphButton.B, GlyphButton.C -> {
                    _currentScreen = "MENU"
                    play(D3V2AudioManager.Cue.SELECT)
                }
            }

            "BATTLE" -> when (button) {
                GlyphButton.A -> handleBattleA()
                GlyphButton.B -> handleBattleB()
                GlyphButton.C -> handleBattleC()
            }

            "EVENT" -> when (button) {
                GlyphButton.A -> handleEventA()
                GlyphButton.B -> handleEventB()
                GlyphButton.C -> handleEventC()
            }
        }
    }

    private fun handleMenuSelect() {
        when (menuIndex) {
            0 -> {
                _currentScreen = "CHARS"
                viewerIndex = state.currentChar
                play(D3V2AudioManager.Cue.SELECT)
            }

            1 -> {
                _currentScreen = "MAP"
                mapPreviewArea = state.currentMap
                play(D3V2AudioManager.Cue.SELECT)
            }

            2 -> {
                _currentScreen = "EGGS"
                viewerEggIndex = 0
                play(D3V2AudioManager.Cue.SELECT)
            }

            3 -> {
                startSlotGame()
            }

            4, 5 -> {
                play(D3V2AudioManager.Cue.CANCEL)
            }
        }
    }

    private fun startSlotGame() {
        slotRoll1 = Random.nextInt(16)
        slotRoll2 = Random.nextInt(16)
        slotPhase = "ROLL"
        slotStop1 = false
        slotStop2 = false
        slotCounter1 = 0
        slotCounter2 = 0
        slotAnimation = false
        slotResultDistance = 0
        slotResultApplied = false
        slotEggReward = false
        _currentScreen = "SLOT"
        play(D3V2AudioManager.Cue.SELECT)
    }

    private fun handleSlotConfirm() {
        if (slotResultApplied) {
            _currentScreen = "MENU"
            play(D3V2AudioManager.Cue.SELECT)
            return
        }
        if (!slotStop1) {
            slotStop1 = true
            slotPhase = "STOP_1"
            play(D3V2AudioManager.Cue.SELECT)
            return
        }
        if (!slotStop2) {
            slotStop2 = true
            slotPhase = "STOP_2"
            resolveSlotResult()
            return
        }
    }

    private fun resolveSlotResult() {
        val points = intArrayOf(1, 3, -1, 1, 2, -1, 1, -1, 1, -1, 1, -1, -1, -1, 2, -1)
        val point1 = points.getOrElse(slotRoll1) { -1 }
        val point2 = points.getOrElse(slotRoll2) { -1 }
        slotEggReward = point1 == 2 && point2 == 2
        if (slotEggReward) {
            val locked = state.currentProfile().compatibleEggs.filter { !state.eggsUnlocked.getOrElse(it) { true } }
            if (locked.isNotEmpty()) {
                val reward = locked.random()
                state.eggsUnlocked[reward] = true
                helperText = "EGG+$reward"
            } else {
                helperText = "ALL EGGS"
            }
            play(D3V2AudioManager.Cue.START)
        } else {
            val total = max(0, point1) + max(0, point2)
            slotResultDistance = total * 100
            if (slotResultDistance > 0) {
                state.distance = max(0, state.distance - slotResultDistance)
                if (!state.middleBossDefeat && state.currentArea == 0 && state.distance < 14000) {
                    state.distance = 14001
                } else if (!state.middleBossDefeat && state.currentArea == 1 && state.distance < 16000) {
                    state.distance = 16001
                }
            }
            helperText = "DIST-${slotResultDistance}"
            play(D3V2AudioManager.Cue.SELECT)
        }
        slotResultApplied = true
        _currentScreen = "SLOT_RESULT"
        markDirty()
    }

    private fun handleBattleA() {
        when (battlePhase) {
            "ALERT" -> {
                battlePhase = "MENU"
                battlePhaseTicks = 0
                play(D3V2AudioManager.Cue.SELECT)
            }

            "MENU" -> handleBattleMenuSelect()

            "READY_GO" -> {
                battlePushPress += 2
                play(D3V2AudioManager.Cue.SHAKE)
            }

            "MINE_ATTACK", "ENEMY_ATTACK" -> {
                battlePhaseTicks += 4
            }

            "RESULT", "FINISH" -> {
                finishBattleReturn()
            }
        }
    }

    private fun handleBattleB() {
        when (battlePhase) {
            "MENU" -> {
                battleMenuIndex = (battleMenuIndex + 1) % 5
                play(D3V2AudioManager.Cue.SELECT)
            }

            "READY_GO" -> {
                battlePushPress += 1
                play(D3V2AudioManager.Cue.SHAKE)
            }
        }
    }

    private fun handleBattleC() {
        when (battlePhase) {
            "MENU" -> {
                battleMenuIndex = (battleMenuIndex - 1 + 5) % 5
                play(D3V2AudioManager.Cue.SELECT)
            }

            "READY_GO" -> {
                battlePushPress += 1
                play(D3V2AudioManager.Cue.SHAKE)
            }
        }
    }

    private fun handleEventA() {
        when (eventPhase) {
            "ALERT" -> {
                eventPresses += 1
                play(D3V2AudioManager.Cue.SELECT)
            }
            "WALK_OFF" -> {
                eventMenu += 1
                play(D3V2AudioManager.Cue.SELECT)
            }
            "RECOVER" -> {
                eventAnim = true
                play(D3V2AudioManager.Cue.SELECT)
            }
            "RUN" -> {
                eventPush += 2.5f
                play(D3V2AudioManager.Cue.SELECT)
            }
            "SHOP" -> {
                when (eventBuyCardMenu) {
                    0 -> {
                        eventCurrentMenu -= 1
                        if (eventCurrentMenu < 0) eventCurrentMenu = 3
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                    1 -> {
                        eventBuyCardMenu = 3
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                    3 -> {
                        val price = eventSelPrices + (eventSelList[eventCurrentMenu] * 5)
                        if (price > state.dpower) {
                            eventBuyCardMenu = -3
                        } else if (state.digimonUnlocked[eventCurrentMenu]!!) {
                            eventBuyCardMenu = -4
                        } else {
                            state.dpower -= price
                            state.digimonUnlocked[eventCurrentMenu] = true
                            eventBuyCardMenu = 2
                        }
                    }
                    2, -3, -4 -> {
                        eventBuyCardMenu = 0
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                }
            }
            "SAVE" -> {
                eventEnergy = max(0, eventEnergy - 1)
                play(D3V2AudioManager.Cue.SELECT)
            }
        }
    }

    private fun handleEventB() {
        when (eventPhase) {
            "ALERT" -> {
                eventPresses += 1
                play(D3V2AudioManager.Cue.SELECT)
            }
            "WALK_OFF" -> {
                eventMenu += 1
                play(D3V2AudioManager.Cue.SELECT)
            }
            "RECOVER" -> {
                eventAnim = true
                play(D3V2AudioManager.Cue.SELECT)
            }
            "RUN" -> {
                eventPush += 2.5f
                play(D3V2AudioManager.Cue.SELECT)
            }
            "SHOP" -> {
                when (eventBuyCardMenu) {
                    0 -> {
                        eventAnim = true
                        eventBuyCardMenu = -2
                    }
                    1 -> {
                        eventBuyCardMenu = 0
                        play(D3V2AudioManager.Cue.CANCEL)
                    }
                    2 -> {
                        if (state.distance == 0) {
                            eventBuyCardMenu = 0
                        } else {
                            eventBuyCardMenu = -2
                        }
                    }
                    -2 -> {
                        eventBuyCardMenu = 0
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                    -3, -4 -> {
                        eventBuyCardMenu = 0
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                }
            }
            "SAVE" -> {
                eventEnergy = max(0, eventEnergy - 1)
                play(D3V2AudioManager.Cue.SELECT)
            }
        }
    }

    private fun handleEventC() {
        when (eventPhase) {
            "ALERT" -> {
                eventPresses += 1
                play(D3V2AudioManager.Cue.SELECT)
            }
            "WALK_OFF" -> {
                eventMenu += 1
                play(D3V2AudioManager.Cue.SELECT)
            }
            "RECOVER" -> {
                eventAnim = true
                play(D3V2AudioManager.Cue.SELECT)
            }
            "RUN" -> {
                eventPush += 2.5f
                play(D3V2AudioManager.Cue.SELECT)
            }
            "SHOP" -> {
                when (eventBuyCardMenu) {
                    0 -> {
                        eventCurrentMenu += 1
                        if (eventCurrentMenu > 3) eventCurrentMenu = 0
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                    1 -> {
                        eventBuyCardMenu = 3
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                    2, -2, -3, -4 -> {
                        eventBuyCardMenu = 0
                        play(D3V2AudioManager.Cue.SELECT)
                    }
                }
            }
            "SAVE" -> {
                eventEnergy = max(0, eventEnergy - 1)
                play(D3V2AudioManager.Cue.SELECT)
            }
        }
    }

    private fun resolveEventExit() {
        state.eventStart = false
        eventPhase = "IDLE"
        _currentScreen = "IDLE"
        markDirty()
    }

    private fun handleBattleMenuSelect() {
        val currentProfile = state.currentProfile()
        when (battleMenuIndex) {
            0 -> {
                battlePhase = "READY_GO"
                battlePhaseTicks = 0
                battlePushPress = 0
                battleReadyGoFrame = 0
                play(D3V2AudioManager.Cue.READY_GO)
            }

            1 -> {
                val hasEgg = currentProfile.compatibleEggs.any { state.eggsUnlocked.getOrElse(it) { false } }
                if (hasEgg && battleCurrentEvo == 0) {
                    battleCurrentEvo = 1
                    battleMineHp = currentProfile.hpForLevel(1)
                    play(D3V2AudioManager.Cue.EVO_SMALL)
                } else {
                    play(D3V2AudioManager.Cue.CANCEL)
                }
            }

            2 -> {
                if (battleCurrentEvo < state.evoLevel) {
                    battleCurrentEvo = min(state.evoLevel, battleCurrentEvo + 1)
                    battleMineHp = currentProfile.hpForLevel(battleCurrentEvo)
                    play(D3V2AudioManager.Cue.EVO)
                } else {
                    play(D3V2AudioManager.Cue.CANCEL)
                }
            }

            3 -> {
                val nextParty = nextPartyIndex(state.currentChar, 1)
                if (nextParty != state.currentChar) {
                    state.currentChar = nextParty
                    battleSwapIndex = nextParty
                    battleMineHp = state.currentProfile().hpForLevel(0)
                    play(D3V2AudioManager.Cue.CHANGE)
                    markDirty()
                } else {
                    play(D3V2AudioManager.Cue.CANCEL)
                }
            }

            4 -> {
                battleResultText = "ESCAPED"
                battlePhase = "FINISH"
                battlePhaseTicks = 0
                play(D3V2AudioManager.Cue.CANCEL)
            }
        }
    }

    private fun applySingleStep() {
        if (!acceptsWalkingProgress()) return

        val now = SystemClock.elapsedRealtime()
        state.steps += 1
        state.distance = max(0, state.distance - 1)
        if (state.steps % 100 == 0 && state.dpower < 99) {
            state.dpower += 1
        }

        stepActive = true
        stepPoseEndsAtMs = now + STEP_POSE_MS
        battlePending = false
        lastAction = "STEP"
        lastActionAtMs = now

        if (!state.middleBossDefeat && state.currentArea == 0 && state.distance == 14000) {
            triggerEncounter(D3V2Encounter("boss", state.distance, state.steps, state.dpower, state.currentArea), middleBoss = true)
        } else if (!state.middleBossDefeat && state.currentArea == 1 && state.distance == 16000) {
            triggerEncounter(D3V2Encounter("boss", state.distance, state.steps, state.dpower, state.currentArea), middleBoss = true)
        } else if (state.distance == 0) {
            triggerEncounter(D3V2Encounter("boss", 0, state.steps, state.dpower, state.currentArea))
        } else if (state.steps % 500 == 0) {
            val type = if (state.lastEncounterIsBattle && Random.nextInt(100) < 50) "event" else "battle"
            triggerEncounter(D3V2Encounter(type, state.distance, state.steps, state.dpower, state.currentArea))
        }
    }

    private fun triggerEncounter(encounter: D3V2Encounter, middleBoss: Boolean = false) {
        lastEncounter = encounter
        lastEncounterType = encounter.type
        battlePending = true
        state.battleStart = encounter.type == "battle" || encounter.type == "boss"
        state.eventStart = encounter.type == "event"
        state.lastEncounterIsBattle = state.battleStart

        if (encounter.type == "event") {
            _currentScreen = "EVENT"
            eventPhase = "ALERT"
            eventSubtype = ""
            eventMenu = 0
            eventPresses = 0
            eventPos = 8
            eventHappy = false
            eventAnim = true
            eventCurrentRecoverIndex = 0
            eventPush = 0
            eventSelList = intArrayOf(0, 0, 0, 0)
            eventSelPrices = 0
            eventCurrentMenu = 0
            eventBuyCardMenu = -1
            eventEnergy = 10
            eventCurrentEvoCard = 0
            helperText = "Event found"
            happy = true
            happyAnimation = true
            play(D3V2AudioManager.Cue.CHANGE)
            markDirty()
            return
        }

        state.battles += 1
        val enemyId = chooseEnemyId(encounter.type == "boss", middleBoss)
        val enemy = D3V2State.D3V2_ENEMIES[enemyId]
        val profile = state.currentProfile()

        battleEnemyId = enemyId
        battleEnemyName = enemy.name
        battleBoss = encounter.type == "boss"
        battleEnemyHp = enemy.hp
        battleMineHp = profile.hpForLevel(0)
        battleCurrentEvo = 0
        battleTurn = 0
        battlePhase = "ALERT"
        battlePhaseTicks = 0
        battleMenuIndex = 0
        battlePushPress = 0
        battleAttackTurn = 0
        battleAttackPosX = 0
        battleAttackAnimation = false
        battleResultText = ""
        _currentScreen = "BATTLE"
        play(D3V2AudioManager.Cue.ENCOUNTER)
        markDirty()
    }

    private fun chooseEnemyId(isBoss: Boolean, middleBoss: Boolean): Int {
        if (isBoss) {
            val bossPair = state.currentBossPair()
            return if (middleBoss || (!state.middleBossDefeat && state.currentArea in 0..1 && state.distance > 0)) {
                bossPair.first()
            } else {
                bossPair.last()
            }
        }
        val enemyPool = state.currentEnemyPool()
        return enemyPool[Random.nextInt(enemyPool.size)]
    }

    private fun advanceFrame(now: Long) {
        mapBlinkVisible = (frameCounter / 6) % 2 == 0

        if (stepActive && now >= stepPoseEndsAtMs) {
            stepActive = false
        }

        if (happyAnimation && frameCounter % 12 == 0) {
            happyAnimation = false
        }

        if (autoWalkEnabled && acceptsWalkingProgress() && frameCounter % AUTO_WALK_INTERVAL_FRAMES == 0) {
            applySingleStep()
        }

        when (_currentScreen) {
            "BOOT" -> advanceBoot()
            "SLOT" -> advanceSlotFrame()
            "BATTLE" -> advanceBattleFrame()
            "EVENT" -> advanceEventFrame()
        }
    }

    private fun advanceEventFrame() {
        when (eventPhase) {
            "ALERT" -> {
                eventAnim = (frameCounter / 6) % 2 == 0
                eventPresses += 1
                if (eventPresses > 2) {
                    eventPhase = "WALK_OFF"
                    eventPos = 8
                    eventAnim = true
                    eventMenu = 0
                }
            }

            "WALK_OFF" -> {
                eventPos -= 1
                eventAnim = (frameCounter / 6) % 2 == 0
                if (eventPos <= -18) {
                    resolveWalkOff()
                }
            }

            "RECOVER" -> advanceEventRecover()
            "RUN" -> advanceEventRun()
            "SHOP" -> advanceEventShop()
            "SAVE" -> advanceEventSave()
        }
    }

    private fun resolveWalkOff() {
        val countAvailable = state.digimonUnlocked.count { it }
        val countInParty = state.digimonParty.count { it }
        val moreCharsAvailable = countAvailable > countInParty
        val isVeemonSpecial = state.eventStart && state.distance == 0 &&
            state.areaStatus[state.currentArea] == 0 &&
            state.currentMap == 5 &&
            state.digimonParty.take(6).all { it } &&
            state.digimonParty.drop(6).all { it } &&
            state.areaStatus.take(4).all { it == 4 } &&
            state.areaStatus[3] == 1

        val eventChoice = when {
            isVeemonSpecial -> 0
            moreCharsAvailable && eventMenu == 0 -> 0
            countInParty > 2 && state.currentMap != 5 -> 1
            eventMenu != 0 -> 1
            else -> if (state.areaStatus[state.currentArea] == 1 && state.distance == 0) 3 else 2
        }

        eventMenu = eventChoice
        eventSubtype = when (eventChoice) {
            0 -> "RECOVER"
            1 -> "RUN"
            2 -> "SHOP"
            3 -> "SAVE"
            else -> "SHOP"
        }
        eventPhase = eventSubtype
        eventPos = 8
        eventAnim = true
        eventPush = 0
        eventEnergy = 10
        eventCurrentEvoCard = when {
            state.currentMap == 0 && state.digimonUnlocked[6] -> 5
            state.currentMap == 0 -> 1
            state.currentMap == 1 -> 2
            state.currentMap == 2 -> 3
            else -> 0
        }
        eventSelPrices = (Random.nextInt(5) + 2) * 5
        eventSelList = intArrayOf(
            Random.nextInt(4),
            Random.nextInt(4),
            Random.nextInt(4),
            Random.nextInt(4)
        )
        eventCurrentMenu = 0
        eventBuyCardMenu = -1
        play(D3V2AudioManager.Cue.ENCOUNTER)
        markDirty()
    }

    private fun advanceEventRecover() {
        if (eventPos < 24) {
            eventPos += 1
            eventAnim = (frameCounter / 6) % 2 == 0
        } else {
            eventHappy = true
            eventAnim = (frameCounter / 6) % 2 == 0
            if (eventPos >= 30) {
                state.eventStart = false
                eventPhase = "IDLE"
                _currentScreen = "IDLE"
                markDirty()
            }
        }
    }

    private fun advanceEventRun() {
        eventPush += 2
        if (eventPush > 40) {
            state.distance += 500
            state.eventStart = false
            eventPhase = "IDLE"
            _currentScreen = "IDLE"
            eventHappy = true
            markDirty()
        } else if (eventPush > 60) {
            state.dpower = 0
            state.distance += 500
            state.eventStart = false
            eventPhase = "IDLE"
            _currentScreen = "IDLE"
            markDirty()
        }
    }

    private fun advanceEventShop() {
        when (eventBuyCardMenu) {
            -1 -> {
                eventAnim = (frameCounter / 6) % 2 == 0
                if (frameCounter % 30 == 0) {
                    eventBuyCardMenu = 0
                }
            }
            0 -> {
                eventAnim = (frameCounter / 6) % 2 == 0
                if (frameCounter % 30 == 0) {
                    eventBuyCardMenu = 1
                }
            }
            1 -> {
                val price = eventSelPrices + (eventSelList[eventCurrentMenu] * 5)
                if (price > state.dpower) {
                    eventBuyCardMenu = -3
                } else if (state.digimonUnlocked[eventSelList[eventCurrentMenu]]!!) {
                    eventBuyCardMenu = -4
                } else {
                    eventBuyCardMenu = 3
                }
            }
            3 -> {
                state.dpower -= (eventSelPrices + (eventSelList[eventCurrentMenu] * 5))
                state.digimonUnlocked[eventSelList[eventCurrentMenu]] = true
                eventBuyCardMenu = 2
            }
            2 -> {
                eventAnim = (frameCounter / 6) % 2 == 0
                if (frameCounter % 60 == 0) {
                    if (state.distance == 0 && state.currentArea != 3) {
                        state.areaStatus[state.currentArea] = 2
                        state.areaStatus[state.currentArea] = 0
                        state.currentArea += 1
                        if (state.areaStatus.take(3).all { it == 0 } && state.areaStatus[3] == 0) {
                            state.areaStatus[3] = 1
                            state.distance = 1000
                        }
                    }
                    state.eventStart = false
                    eventPhase = "IDLE"
                    _currentScreen = "IDLE"
                    markDirty()
                }
            }
            -3, -4 -> {
                eventAnim = (frameCounter / 6) % 2 == 0
                if (frameCounter % 90 == 0) {
                    eventBuyCardMenu = 0
                }
            }
        }
    }

    private fun advanceEventSave() {
        eventEnergy = max(0, eventEnergy - 1)
        if (eventEnergy == 0) {
            state.distance += 500
            state.eventStart = false
            eventPhase = "IDLE"
            _currentScreen = "IDLE"
            markDirty()
        } else if (state.dpower >= 99) {
            state.dpower = 99
            if (eventCurrentEvoCard > 0) {
                state.digimonUnlocked[eventCurrentEvoCard - 1] = true
            }
            state.eventStart = false
            eventPhase = "IDLE"
            _currentScreen = "IDLE"
            eventHappy = true
            markDirty()
        }
    }

    private fun advanceBoot() {
        bootFrame += 1
        when (bootStage) {
            0 -> {
                if (bootFrame == 1) play(D3V2AudioManager.Cue.START)
                if (bootFrame >= BOOT_STAGE_0_FRAMES) {
                    bootStage = 1
                    bootFrame = 0
                }
            }

            else -> {
                if (bootFrame >= BOOT_STAGE_1_FRAMES) {
                    state.startSequencePending = false
                    _currentScreen = "IDLE"
                    bootVisible = false
                    markDirty()
                }
            }
        }
    }

    private fun advanceBattleFrame() {
        battlePhaseTicks += 1
        when (battlePhase) {
            "ALERT" -> if (battlePhaseTicks >= 18) {
                battlePhase = "MENU"
                battlePhaseTicks = 0
            }

            "READY_GO" -> {
                battleReadyGoFrame = if (battlePhaseTicks < 12) 0 else 1
                if (battlePhaseTicks >= 24) {
                    battlePhase = "MINE_ATTACK"
                    battlePhaseTicks = 0
                    battleAttackTurn = 0
                    battleAttackPosX = 0
                    battleAttackAnimation = true
                    play(D3V2AudioManager.Cue.ATTACK)
                }
            }

            "MINE_ATTACK" -> {
                battleAttackTurn += 1
                battleAttackAnimation = battleAttackTurn % 4 < 2
                battleAttackPosX = min(24, battleAttackTurn)
                if (battleAttackTurn == 18) {
                    play(D3V2AudioManager.Cue.ATTACK_DEFENSE)
                }
                if (battleAttackTurn == 35) {
                    play(D3V2AudioManager.Cue.ATTACK_HIT)
                }
                if (battleAttackTurn >= 46) {
                    battleEnemyHp = max(0, battleEnemyHp - max(1, state.currentProfile().hpForLevel(battleCurrentEvo) / 4))
                    if (battleEnemyHp == 0) {
                        state.wins += 1
                        if (battleBoss) {
                            state.middleBossDefeat = true
                        }
                        battleResultText = "VICTORY"
                        battlePhase = "RESULT"
                    } else {
                        battlePhase = "ENEMY_ATTACK"
                    }
                    battlePhaseTicks = 0
                    markDirty()
                }
            }

            "ENEMY_ATTACK" -> {
                battleAttackTurn += 1
                battleAttackAnimation = battleAttackTurn % 4 < 2
                battleAttackPosX = min(24, battleAttackTurn)
                if (battleAttackTurn == 18) {
                    play(D3V2AudioManager.Cue.ATTACK_DEFENSE)
                }
                if (battleAttackTurn == 35) {
                    play(D3V2AudioManager.Cue.ATTACK_HIT)
                }
                if (battleAttackTurn >= 46) {
                    battleMineHp = max(0, battleMineHp - 1)
                    if (battleMineHp == 0) {
                        state.defeat = true
                        defeat = true
                        battleResultText = "DEFEAT"
                        battlePhase = "RESULT"
                    } else {
                        battlePhase = "MENU"
                    }
                    battlePhaseTicks = 0
                    battleAttackTurn = 0
                    markDirty()
                }
            }

            "RESULT" -> if (battlePhaseTicks >= 14) {
                battlePhase = "FINISH"
                battlePhaseTicks = 0
            }

            "FINISH" -> if (battlePhaseTicks >= 8) {
                finishBattleReturn()
            }
        }
    }

    private fun advanceSlotFrame() {
        if (slotResultApplied) return
        if (!slotStop1) {
            slotCounter1 += 1
            if (slotCounter1 >= 6) {
                slotCounter1 = 0
                slotRoll1 = (slotRoll1 + 1) % 16
                slotAnimation = !slotAnimation
            }
        }
        if (!slotStop2) {
            slotCounter2 += 1
            if (slotCounter2 >= 6) {
                slotCounter2 = 0
                slotRoll2 = (slotRoll2 + 1) % 16
                slotAnimation = !slotAnimation
            }
        }
    }

    private fun finishBattleReturn() {
        state.battleStart = false
        state.eventStart = false
        battlePending = false
        _currentScreen = "IDLE"
        battlePhase = "IDLE"
        battlePhaseTicks = 0
        happyAnimation = false
        markDirty(force = true)
    }

    private fun acceptsWalkingProgress(): Boolean =
        _currentScreen in setOf("IDLE", "STATUS", "MENU", "MAP", "CHARS", "EGGS")

    private fun cycleParty(direction: Int) {
        val next = nextPartyIndex(state.currentChar, direction)
        state.currentChar = next
        viewerIndex = next
        markDirty()
    }

    private fun nextPartyIndex(from: Int, direction: Int): Int {
        var index = from
        val size = state.digimonParty.size
        repeat(size) {
            index = (index + direction + size) % size
            if (state.digimonParty[index]) return index
        }
        return from
    }

    private fun play(cue: D3V2AudioManager.Cue) {
        audio.play(cue, state.soundEnabled)
    }

    private fun markDirty(force: Boolean = false) {
        pendingSave = true
        if (force) {
            saveRepository.save(state)
            pendingSave = false
        }
    }

    private fun flushSaveIfNeeded() {
        if (!pendingSave) return
        if (frameCounter % 15 != 0) return
        saveRepository.save(state)
        pendingSave = false
    }

    private fun copyStateFrom(other: D3V2State) {
        state.startSequencePending = other.startSequencePending
        state.notificationsEnabled = other.notificationsEnabled
        state.touchEnabled = other.touchEnabled
        state.shakeEnabled = other.shakeEnabled
        state.soundEnabled = other.soundEnabled
        state.gridEnabled = other.gridEnabled
        state.scale = other.scale
        state.vista = other.vista
        state.enableLogs = other.enableLogs
        state.distance = other.distance
        state.steps = other.steps
        state.dpower = other.dpower
        state.battles = other.battles
        state.wins = other.wins
        state.currentChar = other.currentChar
        state.evoLevel = other.evoLevel
        state.defeat = other.defeat
        state.battleStart = other.battleStart
        state.eventStart = other.eventStart
        state.lastEncounterIsBattle = other.lastEncounterIsBattle
        state.autoBattle = other.autoBattle
        state.isTowerDestroy = other.isTowerDestroy
        state.isHappy = other.isHappy
        state.totalPlaytime = other.totalPlaytime
        state.middleBossDefeat = other.middleBossDefeat
        state.currentMap = other.currentMap
        state.currentArea = other.currentArea
        state.areaStatus = other.areaStatus.copyOf()
        state.playerX = other.playerX
        state.playerY = other.playerY
        state.mapOrder = other.mapOrder.copyOf()
        state.currentMapOrder = other.currentMapOrder.copyOf()
        state.digimonUnlocked = other.digimonUnlocked.copyOf()
        state.digimonParty = other.digimonParty.copyOf()
        state.eggsUnlocked = other.eggsUnlocked.copyOf()
        completedAreas = state.areaStatus.copyOf()
        mapPreviewArea = state.currentMap
        viewerIndex = state.currentChar
            viewerEggIndex = 0
            evoMenuIndex = 0
            evoStatHp = 0
            evoStatAttack = 0
            happy = state.isHappy
            defeat = state.defeat
    }

    private fun buildSnapshot(): D3V2PhoneVisualSnapshot {
        statusBarFrame = battleMineHp.coerceIn(0, 8)
        return D3V2PhoneVisualSnapshot(
            screen = _currentScreen,
            currentChar = state.currentChar,
            selectedChar = viewerIndex,
            menuIndex = menuIndex,
            bootStage = bootStage,
            bootFrame = bootFrame,
            bootVisible = bootVisible,
            bootSlideX = bootSlideX,
            distance = state.distance,
            steps = state.steps,
            dpower = state.dpower,
            wins = state.wins,
            battles = state.battles,
            area = state.currentArea,
            mapPreviewArea = mapPreviewArea,
            mapBlinkVisible = mapBlinkVisible,
            mapTargetDistance = mapTargetDistance,
            completedAreas = completedAreas,
            finishOffset = 0,
            finishAnimFrame = 0,
            statusPage = statusPage,
            statusMode = statusMode,
            statusDetailPage = statusDetailPage,
            statusBarFrame = statusBarFrame,
            autorun = autoWalkEnabled,
            stepActive = stepActive,
            happy = happy,
            happyAnimation = happyAnimation,
            defeat = defeat,
            battlePending = battlePending,
            lastEncounterType = lastEncounterType,
            finishReturnX = 0,
            viewerIndex = viewerIndex,
            viewerEggIndex = viewerEggIndex,
            evoMenuIndex = evoMenuIndex,
            evoStatHp = evoStatHp,
            evoStatAttack = evoStatAttack,
            helperText = helperText,
            slot = if (_currentScreen == "SLOT" || _currentScreen == "SLOT_RESULT") {
                D3V2PhoneSlotSnapshot(
                    roll1 = slotRoll1,
                    roll2 = slotRoll2,
                    phase = slotPhase,
                    stop1 = slotStop1,
                    stop2 = slotStop2,
                    counter1 = slotCounter1,
                    counter2 = slotCounter2,
                    animation = slotAnimation,
                    resultDistance = slotResultDistance,
                    resultApplied = slotResultApplied
                )
            } else {
                null
            },
            card = null,
            battle = if (_currentScreen == "BATTLE") {
                D3V2PhoneBattleSnapshot(
                    enemyId = battleEnemyId,
                    enemyName = battleEnemyName,
                    boss = battleBoss,
                    mineHp = battleMineHp,
                    enemyHp = battleEnemyHp,
                    currentEvo = battleCurrentEvo,
                    turn = battleTurn,
                    phase = battlePhase,
                    phaseTicks = battlePhaseTicks,
                    menuIndex = battleMenuIndex,
                    pushPress = battlePushPress,
                    evoCharge = battleEvoCharge,
                    swapIndex = battleSwapIndex,
                    evoSuccess = battleEvoSuccess,
                    resultText = battleResultText,
                    readyGoFrame = battleReadyGoFrame,
                    evoMenu = battleEvoMenu,
                    evoPosY = battleEvoPosY,
                    evoAnimation = battleEvoAnimation,
                    finishEvo = battleFinishEvo,
                    finishFilter = battleFinishFilter,
                    finishSlideX = battleFinishSlideX,
                    resultAnimation = battleResultAnimation,
                    attackTurn = battleAttackTurn,
                    attackPosX = battleAttackPosX,
                    attackAnimation = battleAttackAnimation
                )
            } else {
                null
            },
            rescue = null,
            event = if (_currentScreen == "EVENT") {
                D3V2PhoneEventSnapshot(
                    phase = eventPhase,
                    subtype = eventSubtype,
                    menu = eventMenu,
                    presses = eventPresses,
                    pos = eventPos,
                    happy = eventHappy,
                    anim = eventAnim,
                    currentRecoverIndex = eventCurrentRecoverIndex,
                    push = eventPush.toInt(),
                    selList = eventSelList,
                    selPrices = eventSelPrices,
                    currentMenu = eventCurrentMenu,
                    buyCardMenu = eventBuyCardMenu,
                    energy = eventEnergy
                )
            } else {
                null
            }
        )
    }
}
