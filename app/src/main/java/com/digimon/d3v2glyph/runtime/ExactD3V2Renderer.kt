package com.digimon.d3v2glyph.runtime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.Log
import kotlin.math.roundToInt

data class D3V2PhoneBattleSnapshot(
    val enemyId: Int,
    val enemyName: String,
    val boss: Boolean,
    val mineHp: Int,
    val enemyHp: Int,
    val currentEvo: Int,
    val turn: Int,
    val phase: String,
    val phaseTicks: Int,
    val menuIndex: Int,
    val pushPress: Int,
    val evoCharge: Int,
    val swapIndex: Int,
    val evoSuccess: Boolean,
    val resultText: String,
    val readyGoFrame: Int,
    val evoMenu: Int,
    val evoPosY: Int,
    val evoAnimation: Boolean,
    val finishEvo: Int,
    val finishFilter: Boolean,
    val finishSlideX: Int,
    val resultAnimation: Boolean,
    val attackTurn: Int,
    val attackPosX: Int,
    val attackAnimation: Boolean
)

data class D3V2PhoneRescueSnapshot(
    val charIndex: Int,
    val charge: Int,
    val phase: Int,
    val visible: Boolean,
    val filter: Int
)

data class D3V2PhoneEventSnapshot(
    val phase: String,
    val subtype: String,
    val menu: Int,
    val presses: Int,
    val pos: Int,
    val happy: Boolean,
    val anim: Boolean,
    val currentRecoverIndex: Int,
    val push: Int,
    val selList: IntArray,
    val selPrices: Int,
    val currentMenu: Int,
    val buyCardMenu: Int,
    val energy: Int
)

data class D3V2PhoneSlotSnapshot(
    val roll1: Int,
    val roll2: Int,
    val phase: String,
    val stop1: Boolean,
    val stop2: Boolean,
    val counter1: Int,
    val counter2: Int,
    val animation: Boolean,
    val resultDistance: Int,
    val resultApplied: Boolean
)

data class D3V2PhoneCardSnapshot(
    val roundIndex: Int,
    val totalPointUnits: Int,
    val roll1: Int,
    val roll2: Int,
    val press1: Boolean,
    val press2: Boolean,
    val counter: Int,
    val phase: String,
    val animation: Boolean,
    val roundPointUnits: Int,
    val resultDistance: Int,
    val resultApplied: Boolean
)

data class D3V2PhoneVisualSnapshot(
    val screen: String,
    val currentChar: Int,
    val selectedChar: Int,
    val menuIndex: Int,
    val bootStage: Int,
    val bootFrame: Int,
    val bootVisible: Boolean,
    val bootSlideX: Int,
    val distance: Int,
    val steps: Int,
    val dpower: Int,
    val wins: Int,
    val battles: Int,
    val area: Int,
    val mapPreviewArea: Int,
    val mapBlinkVisible: Boolean,
    val mapTargetDistance: Int,
    val completedAreas: IntArray,
    val finishOffset: Int,
    val finishAnimFrame: Int,
    val statusPage: Int,
    val statusMode: Int,
    val statusDetailPage: Int,
    val statusBarFrame: Int,
    val autorun: Boolean,
    val stepActive: Boolean,
    val happy: Boolean,
    val happyAnimation: Boolean,
    val defeat: Boolean,
    val battlePending: Boolean,
    val lastEncounterType: String,
    val finishReturnX: Int,
    val viewerIndex: Int,
    val viewerEggIndex: Int,
    val evoMenuIndex: Int,
    val evoStatHp: Int,
    val evoStatAttack: Int,
    val helperText: String,
    val slot: D3V2PhoneSlotSnapshot?,
    val card: D3V2PhoneCardSnapshot?,
    val battle: D3V2PhoneBattleSnapshot?,
    val rescue: D3V2PhoneRescueSnapshot?,
    val event: D3V2PhoneEventSnapshot?
)

class ExactD3V2Renderer(
    private val spriteLibrary: D3V2SpriteLibrary
) {
    companion object {
        private const val PHONE_WIDTH = 160
        private const val PHONE_HEIGHT = 160
        private const val CONTENT_WIDTH = 32
        private const val CONTENT_HEIGHT = 16
        private const val GLYPH_SIZE = 25
        private const val GLYPH_SPRITE_LUMA_THRESHOLD = 160
        private const val GLYPH_CROP_LEFT = (CONTENT_WIDTH - GLYPH_SIZE) / 2
        private const val GLYPH_CONTENT_TOP = 5
        private const val STATUS_PANEL_SPRITE = "spr_status_0_processed"
        private const val MENU_SPRITE = "spr_menu_d3_v2"
        private const val STATUS_PAGER_SPRITE = "spr_menu_stats"
        private const val STATUS_MODE_SPRITE = "spr_menu_stats_d3_v1"
        private const val MAP_SPRITE = "spr_map_d3_v1"
        private const val HP_BAR_SPRITE = "spr_hp_d3_v1"
        private const val BATTLE_MENU_SPRITE = "spr_battle_menu_d3_v2"
        private const val PUSH_SPRITE = "spr_push_d3_v1"
        private const val READY_GO_SPRITE = "spr_ready_go_d3_v1"
        private const val ATTACK_SPRITE = "spr_attack_d3"
        private const val ATTACK_SMALL_SPRITE = "spr_attack_d3_v1_small"
        private const val FINISH_SPRITE = "spr_finish_d3_v1"
        private val MAP_POSITIONS = arrayOf(
            intArrayOf(22, 4), intArrayOf(22, 9), intArrayOf(14, 9),
            intArrayOf(7, 9), intArrayOf(7, 4), intArrayOf(13, 4), intArrayOf(17, 4)
        )
    }

    private val phoneBitmap = Bitmap.createBitmap(PHONE_WIDTH, PHONE_HEIGHT, Bitmap.Config.ARGB_8888)
    private val phoneCanvas = Canvas(phoneBitmap)
    private val contentBitmap = Bitmap.createBitmap(CONTENT_WIDTH, CONTENT_HEIGHT, Bitmap.Config.ARGB_8888)
    private val contentCanvas = Canvas(contentBitmap)
    private val glyphBitmap = Bitmap.createBitmap(GLYPH_SIZE, GLYPH_SIZE, Bitmap.Config.ARGB_8888)
    private val glyphCanvas = Canvas(glyphBitmap)
    private val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D1611")
        style = Paint.Style.FILL
    }
    private val shellBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#5D865D")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val lcdFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val lcdFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E7F1E4")
        textSize = 10f
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D7E4D2")
        textSize = 9f
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = false
        isDither = false
    }
    private val srcRect = Rect()
    private val dstRect = Rect()
    private var lastLoggedScreen: String? = null
    private var lastLoggedStatusPage = -1
    private var lastLoggedStatusMode = -1

    fun render(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int): Bitmap {
        phoneCanvas.drawColor(Color.parseColor("#11161A"))
        val shellRect = RectF(10f, 6f, 150f, 126f)
        val lcdRect = RectF(18f, 18f, 142f, 94f)
        phoneCanvas.drawRoundRect(shellRect, 12f, 12f, shellPaint)
        phoneCanvas.drawRoundRect(shellRect, 12f, 12f, shellBorderPaint)
        phoneCanvas.drawRoundRect(lcdRect, 6f, 6f, Paint(shellPaint).apply { color = Color.parseColor("#16231D") })
        renderContent(snapshot, frameCounter)
        srcRect.set(0, 0, CONTENT_WIDTH, CONTENT_HEIGHT)
        dstRect.set(lcdRect.left.roundToInt(), lcdRect.top.roundToInt(), lcdRect.right.roundToInt(), lcdRect.bottom.roundToInt())
        phoneCanvas.drawBitmap(contentBitmap, srcRect, dstRect, bitmapPaint)
        phoneCanvas.drawRoundRect(lcdRect, 6f, 6f, shellBorderPaint)
        phoneCanvas.drawText("D3 V2", PHONE_WIDTH / 2f, 110f, labelPaint)
        phoneCanvas.drawText(hintText(snapshot), 18f, 144f, hintPaint)
        return phoneBitmap
    }

    fun renderContent(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int): Bitmap {
        contentCanvas.drawColor(Color.WHITE)
        when (snapshot.screen) {
            "BOOT" -> drawBoot(snapshot, frameCounter)
            "SELECT" -> drawSelect(snapshot)
            "IDLE" -> drawIdle(snapshot, frameCounter)
            "MENU" -> drawMenu(snapshot)
            "CHARS" -> drawChars(snapshot, frameCounter)
            "EGGS" -> drawEggs(snapshot, frameCounter)
            "EVO_MENU" -> drawEvoMenu(snapshot)
            "EVO_CHAR" -> drawEvoChar(snapshot, frameCounter)
            "EVO_EGG" -> drawEvoEgg(snapshot, frameCounter)
            "EVO_STATS" -> drawEvoStats(snapshot)
            "SLOT" -> drawSlot(snapshot)
            "SLOT_RESULT" -> drawSlotResult(snapshot)
            "CARD" -> drawCard(snapshot)
            "CARD_RESULT" -> drawCardResult(snapshot)
            "STATUS" -> drawStatus(snapshot)
            "STATUS_SELECT" -> drawStatusSelect(snapshot)
            "STATUS_MENU" -> drawStatusMenu(snapshot)
            "STATUS_DETAIL" -> drawStatusDetail(snapshot, frameCounter)
            "MAP" -> drawMap(snapshot)
            "MAP_CHANGE" -> drawMapChange(snapshot)
            "FINISH_GAME" -> drawFinishGame(snapshot)
            "FINISH_RETURN" -> drawFinishReturn(snapshot)
            "BATTLE" -> drawBattle(snapshot, frameCounter)
            "RESCUE" -> drawRescue(snapshot)
            "EVENT" -> drawEvent(snapshot, frameCounter)
        }
        return contentBitmap
    }

    fun renderGlyphContent(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int): Bitmap {
        val battle = snapshot.battle
        if (snapshot.screen == "BATTLE" && battle != null && battle.phase in setOf("MINE_ATTACK", "ENEMY_ATTACK") && battle.attackTurn >= 46) {
            return renderGlyphBattleHp(snapshot, battle, frameCounter)
        }
        return renderContent(snapshot, frameCounter)
    }

    private fun drawBoot(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        when (snapshot.bootStage) {
            0 -> drawContentSprite("spr_start", 0, 0, snapshot.bootFrame)
            1 -> drawContentSprite("spr_start_pop", 0, 0, snapshot.bootFrame)
            2 -> { if (snapshot.bootVisible) drawContentSprite(baseSprite(snapshot.selectedChar), 8, 0, 1) }
            3 -> {
                drawContentSprite(STATUS_PANEL_SPRITE, 0, 0)
                drawContentSprite(baseSprite(snapshot.selectedChar), 8, 0, frameCounter / 8)
            }
            4 -> { if (snapshot.bootVisible) drawContentSprite(baseSprite(snapshot.currentChar), 8, 0, frameCounter / 8) }
            5 -> drawContentSprite(baseSprite(snapshot.currentChar), snapshot.bootSlideX, 0, frameCounter / 8)
            else -> {
                if (snapshot.bootVisible) drawContentSprite(baseSprite(snapshot.currentChar), 8, 0, frameCounter / 8)
                else {
                    drawContentSprite(happySprite(snapshot.currentChar), 8, 0, frameCounter / 8)
                    drawContentSprite("spr_happy", 24, 0)
                }
            }
        }
    }

    private fun drawSelect(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite(STATUS_PANEL_SPRITE, 0, 0)
        drawContentSprite(baseSprite(snapshot.selectedChar), 8, 0)
    }

    private fun drawIdle(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        val spriteName = when {
            snapshot.happy && !snapshot.happyAnimation -> happySprite(snapshot.currentChar)
            snapshot.defeat -> defeatSprite(snapshot.currentChar)
            snapshot.stepActive -> stepSprite(snapshot.currentChar)
            else -> baseSprite(snapshot.currentChar)
        }
        drawContentSprite(spriteName, 8, 0, frameCounter / 8)
        if (snapshot.happy && !snapshot.happyAnimation) drawContentSprite("spr_happy", 24, 0)
        else if (snapshot.defeat) drawContentSprite("spr_defeat", 24, 0)
        else if (snapshot.battlePending || snapshot.lastEncounterType == "boss") drawContentSprite("spr_happy", 24, 0)
    }

    private fun drawMenu(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite(MENU_SPRITE, 0, 0, snapshot.menuIndex)
    }

    private fun drawChars(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        drawContentSprite(STATUS_PANEL_SPRITE, 0, 0)
        drawContentSprite(baseSprite(snapshot.viewerIndex), 8, 0, frameCounter / 8)
    }

    private fun drawEggs(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        drawContentSprite(STATUS_PANEL_SPRITE, 0, 0)
        val profile = profile(snapshot.currentChar)
        val eggSprite = profile.compatibleEggs
            .mapNotNull { eggIndex -> profile.armors.firstOrNull { it.eggIndex == eggIndex }?.sprite }
            .getOrNull(snapshot.viewerEggIndex)
        if (eggSprite != null) {
            drawContentSprite(eggSprite, 8, 0, frameCounter / 8)
        } else {
            drawContentSprite(baseSprite(snapshot.currentChar), 8, 0, frameCounter / 8)
        }
    }

    private fun drawEvoMenu(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite("spr_evo_d3_v1", 0, 0, snapshot.evoMenuIndex.coerceIn(0, 11))
    }

    private fun drawEvoChar(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        drawContentSprite(STATUS_PANEL_SPRITE, 0, 0)
        val evolutions = profile(snapshot.currentChar).evolutions
        val selected = evolutions.getOrNull(snapshot.statusDetailPage.coerceIn(0, evolutions.lastIndex))
        if (selected != null) {
            drawContentSprite(selected.sprite, 8, 0, frameCounter / 8)
        } else {
            drawContentSprite(baseSprite(snapshot.currentChar), 8, 0, frameCounter / 8)
        }
    }

    private fun drawEvoEgg(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        drawContentSprite(STATUS_PANEL_SPRITE, 0, 0)
        val profile = profile(snapshot.currentChar)
        val selected = profile.compatibleEggs
            .mapNotNull { eggIndex -> profile.armors.firstOrNull { it.eggIndex == eggIndex } }
            .getOrNull(snapshot.viewerEggIndex)
        if (selected != null) {
            drawContentSprite(selected.sprite, 8, 0, frameCounter / 8)
        } else {
            drawContentSprite(baseSprite(snapshot.currentChar), 8, 0, frameCounter / 8)
        }
    }

    private fun drawEvoStats(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite("spr_show_stats", 0, 0, if (snapshot.helperText == "ARMOR") 0 else 1)
        drawNumberSprite(snapshot.evoStatHp, 8, 2)
        drawNumberSprite(snapshot.evoStatAttack, 22, 2)
    }

    private fun drawSlot(snapshot: D3V2PhoneVisualSnapshot) {
        val slot = snapshot.slot ?: return
        val frame = if (slot.animation) 1 else 0
        drawContentSprite(slotSprite(slot.roll1), 0, 0, frame)
        drawContentSprite(slotSprite(slot.roll2), 16, 0, frame)
    }

    private fun drawSlotResult(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite(STATUS_PAGER_SPRITE, 0, 0, 0)
        drawNumberSprite(snapshot.distance, 25, 8)
    }

    private fun drawCard(snapshot: D3V2PhoneVisualSnapshot) {
        val card = snapshot.card ?: return
        when (card.phase) {
            "REVEAL" -> {
                drawContentSprite("spr_card", 0, 0, card.counter)
                drawContentSprite("spr_card", 16, 0, card.counter)
            }
            "CHOICE" -> {
                drawContentSprite(slotSprite(card.roll1), 0, 0)
                drawContentSprite(slotSprite(card.roll2), 16, 0)
            }
            "SCORE_DISPLAY" -> {
                drawCardResultSprite(card.roll1, card.press1, 0, card.animation)
                drawCardResultSprite(card.roll2, card.press2, 16, card.animation)
            }
        }
    }

    private fun drawCardResult(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite(STATUS_PAGER_SPRITE, 0, 0, 0)
        drawNumberSprite(snapshot.distance, 25, 8)
    }

    private fun drawStatus(snapshot: D3V2PhoneVisualSnapshot) {
        if (lastLoggedScreen != "STATUS" || lastLoggedStatusPage != snapshot.statusPage) {
            val sprite = spriteLibrary.getFrame(STATUS_PAGER_SPRITE, snapshot.statusPage)
            lastLoggedScreen = "STATUS"
            lastLoggedStatusPage = snapshot.statusPage
        }
        drawContentSprite(STATUS_PAGER_SPRITE, 0, 0, snapshot.statusPage)
        when (snapshot.statusPage % 4) {
            0 -> drawNumberSprite(snapshot.distance, 25, 8)
            1 -> drawNumberSprite(snapshot.steps, 25, 8)
            2 -> drawNumberSprite(snapshot.dpower, 21, 8)
            3 -> {
                drawNumberSprite(snapshot.wins, 5, 0)
                drawNumberSprite(snapshot.battles, 26, 0)
                val percentage = if (snapshot.battles > 0) ((snapshot.wins.toFloat() / snapshot.battles.toFloat()) * 100f).roundToInt() else 0
                drawNumberSprite(percentage, 18, 8)
            }
        }
    }

    private fun drawStatusSelect(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite(STATUS_PANEL_SPRITE, 0, 0)
        drawContentSprite(baseSprite(snapshot.currentChar), 8, 0)
    }

    private fun drawStatusMenu(snapshot: D3V2PhoneVisualSnapshot) {
        if (lastLoggedScreen != "STATUS_MENU" || lastLoggedStatusMode != snapshot.statusMode) {
            val sprite = spriteLibrary.getFrame(STATUS_MODE_SPRITE, snapshot.statusMode)
            lastLoggedScreen = "STATUS_MENU"
            lastLoggedStatusMode = snapshot.statusMode
        }
        drawContentSprite(STATUS_MODE_SPRITE, 0, 0, snapshot.statusMode)
    }

    private fun drawStatusDetail(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        drawContentSprite(HP_BAR_SPRITE, 0, 0, snapshot.statusBarFrame)
        val details = profile(snapshot.currentChar).detailSprites()
        drawContentSprite(details[snapshot.statusDetailPage.coerceIn(0, details.lastIndex)], 8, 0, frameCounter / 8)
    }

    private fun drawMap(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite(MAP_SPRITE, 0, 0)
        for (index in MAP_POSITIONS.indices) {
            val pos = MAP_POSITIONS[index]
            if (index == snapshot.mapPreviewArea) {
                if (snapshot.mapBlinkVisible) drawContentSprite("spr_map_cover", pos[0], pos[1], 1)
            } else if (snapshot.completedAreas.getOrNull(index) == 2) {
                drawContentSprite("spr_map_cover", pos[0], pos[1], 1)
            }
        }
    }

    private fun drawMapChange(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite("spr_map_change", 0, 0)
        drawNumberSprite(snapshot.mapTargetDistance, 25, 8)
    }

    private fun drawFinishGame(snapshot: D3V2PhoneVisualSnapshot) {
        if (snapshot.finishOffset > -141) {
            val order = finishOrder(snapshot.currentChar)
            order.forEachIndexed { index, charIndex ->
                drawContentSprite(stepSprite(charIndex), snapshot.finishOffset + (index * 16), 0, snapshot.finishAnimFrame)
            }
        } else {
            drawContentSprite(FINISH_SPRITE, 0, 0, snapshot.finishAnimFrame)
        }
    }

    private fun drawFinishReturn(snapshot: D3V2PhoneVisualSnapshot) {
        drawContentSprite(baseSprite(snapshot.currentChar), snapshot.finishReturnX, 0)
    }

    private fun drawEvent(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        val event = snapshot.event ?: return
        when (event.phase) {
            "ALERT" -> drawEventAlert(snapshot, event, frameCounter)
            "WALK_OFF" -> drawEventWalkOff(snapshot, event, frameCounter)
            "RECOVER" -> drawEventRecover(snapshot, event, frameCounter)
            "RUN" -> drawEventRun(snapshot, event, frameCounter)
            "SHOP" -> drawEventShop(snapshot, event, frameCounter)
            "SAVE" -> drawEventSave(snapshot, event, frameCounter)
        }
    }

    private fun drawEventAlert(snapshot: D3V2PhoneVisualSnapshot, event: D3V2PhoneEventSnapshot, frameCounter: Int) {
        val isVeemonSpecial = snapshot.area == 5 && event.pos == 8
        if (isVeemonSpecial && !event.anim) {
            drawContentSprite("spr_alert", 0, 0)
        } else if (isVeemonSpecial && event.anim) {
            drawContentSprite(happySprite(snapshot.currentChar), 8, 0)
        } else {
            if (event.anim) {
                drawContentSprite("spr_event", 0, 0)
            }
            drawContentSprite(baseSprite(snapshot.currentChar), 8, 0)
        }
    }

    private fun drawEventWalkOff(snapshot: D3V2PhoneVisualSnapshot, event: D3V2PhoneEventSnapshot, frameCounter: Int) {
        drawContentSprite(stepSprite(snapshot.currentChar), event.pos, 0)
    }

    private fun drawEventRecover(snapshot: D3V2PhoneVisualSnapshot, event: D3V2PhoneEventSnapshot, frameCounter: Int) {
        if (!event.happy) {
            drawContentSprite(stepSprite(snapshot.currentChar), event.pos, 0)
        } else if (event.anim) {
            drawContentSprite(happySprite(snapshot.currentChar), event.pos, 0)
        } else {
            drawContentSprite(baseSprite(snapshot.currentChar), event.pos, 0)
        }
    }

    private fun drawEventRun(snapshot: D3V2PhoneVisualSnapshot, event: D3V2PhoneEventSnapshot, frameCounter: Int) {
        if (event.push > 40) {
            drawContentSprite(happySprite(snapshot.currentChar), 8, 0)
        } else {
            drawContentSprite(stepSprite(snapshot.currentChar), event.pos, 0)
        }
    }

    private fun drawEventShop(snapshot: D3V2PhoneVisualSnapshot, event: D3V2PhoneEventSnapshot, frameCounter: Int) {
        when (event.buyCardMenu) {
            0 -> {
                drawContentSprite("spr_select_buy", 0, 0)
                drawContentSprite("spr_card_battle", event.selList[event.currentMenu].coerceIn(0, 3), 16, 0)
            }
            1 -> {
                val price = event.selPrices + (event.selList[event.currentMenu] * 5)
                drawContentSprite("spr_buy", 0, 0)
                drawNumberSprite(price, 21, 8)
            }
            2, 4 -> {
                drawContentSprite(STATUS_PAGER_SPRITE, 0, 0, 2)
                drawNumberSprite(snapshot.dpower, 21, 8)
            }
            3, 5 -> {
                drawContentSprite("spr_card_battle", event.selList[event.currentMenu].coerceIn(0, 3), 4, 0)
                drawContentSprite("spr_numbers", event.selList[event.currentMenu].coerceIn(0, 4), 22, 8)
            }
            -1 -> {
                if (event.anim) {
                    drawContentSprite("spr_shop", 0, 0)
                    val shopSprites = listOf("spr_gigimon", "spr_pokomon", "spr_gummymon")
                    drawContentSprite(shopSprites[frameCounter % 3], 0, 0)
                }
            }
            -2 -> {
                if (event.anim) {
                    drawContentSprite(baseSprite(snapshot.currentChar), 8, 0)
                } else {
                    drawContentSprite(happySprite(snapshot.currentChar), 8, 0)
                    drawContentSprite("spr_happy", 24, 0)
                }
            }
            -3, -4 -> {
                if (event.anim) {
                    drawContentSprite("spr_thanks", 0, 0)
                }
            }
        }
    }

    private fun drawEventSave(snapshot: D3V2PhoneVisualSnapshot, event: D3V2PhoneEventSnapshot, frameCounter: Int) {
        when (event.menu) {
            0 -> {
                drawContentSprite("spr_kalu_step", event.anim, event.pos, 0)
            }
            1 -> {
                drawContentSprite(STATUS_PAGER_SPRITE, 0, 0)
                drawContentSprite(baseSprite(snapshot.currentChar), 8, 0)
            }
            2 -> {
                drawContentSprite("spr_kalu", 0, 0)
                drawContentSprite(stepSprite(snapshot.currentChar), event.pos, 0)
            }
            3 -> {
                drawContentSprite("spr_kalu", 16, 0)
                drawContentSprite(baseSprite(snapshot.currentChar), event.pos + 16, 0)
            }
            4 -> {
                drawContentSprite("spr_ready_set_go", event.pos, 0)
                drawContentSprite(baseSprite(snapshot.currentChar), event.pos + 9 + 16, 0)
                drawNumberSprite(event.energy.coerceAtLeast(0), 21, 8)
            }
            5 -> {
                if (event.energy != 0) {
                    drawContentSprite(baseSprite(snapshot.currentChar), event.pos + 9 + 16, 0)
                } else {
                    drawContentSprite(stepSprite(snapshot.currentChar), event.pos + 9 + 16, 0)
                }
            }
            else -> {
                drawContentSprite(STATUS_PAGER_SPRITE, 0, 0, 2)
                drawNumberSprite(snapshot.dpower, 21, 8)
            }
        }
    }

    private fun drawBattle(snapshot: D3V2PhoneVisualSnapshot, frameCounter: Int) {
        val battle = snapshot.battle ?: return
        when (battle.phase) {
            "ALERT" -> {
                if ((frameCounter / 5) % 2 == 0) drawContentSprite("spr_battle_alert_d3v2", 0, 0)
                drawContentSprite(attackSprite(snapshot.currentChar), 8, 0, frameCounter / 8)
            }
            "MENU" -> drawContentSprite(BATTLE_MENU_SPRITE, 0, 0, battle.menuIndex)
            "PUSH" -> drawContentSprite(PUSH_SPRITE, 0, 0, (frameCounter / 6) % 2)
            "EVO" -> Unit
            "READY_GO" -> drawContentSprite(READY_GO_SPRITE, 0, 0, battle.readyGoFrame.coerceIn(0, 1))
            "EVO_SEQUENCE" -> drawEvoSequence(snapshot, battle)
            "DEVOLVE" -> drawFinishDevolve(snapshot, battle)
            "SWAP" -> {
                drawContentSprite("spr_battle_card", 0, 0)
                drawContentSprite(attackSprite(battle.swapIndex), 8, 0, frameCounter / 8)
            }
            "MINE_ATTACK" -> drawMineAttack(snapshot, battle)
            "ENEMY_ATTACK" -> drawEnemyAttack(snapshot, battle)
            "FINISH" -> drawBattleFinish(snapshot, battle)
            "RESULT" -> drawBattleResult(snapshot, battle)
        }
    }

    private fun drawRescue(snapshot: D3V2PhoneVisualSnapshot) {
        val rescue = snapshot.rescue ?: return
        when {
            rescue.phase == 1 -> drawContentSprite("spr_evo_filter", 0, 0)
            rescue.phase >= 1 -> {
                if (rescue.phase in 17..19) {
                    if (rescue.visible) drawContentSprite(baseSprite(rescue.charIndex), 8, 0)
                    else drawContentSprite(happySprite(rescue.charIndex), 8, 0)
                } else if (rescue.visible) {
                    drawContentSprite(baseSprite(rescue.charIndex), 8, 0)
                }
                drawContentSprite("spr_evo_filter", 0, 0, rescue.filter.coerceIn(0, 2))
            }
            else -> drawContentSprite(baseSprite(rescue.charIndex), 8, 0)
        }
    }

    private fun drawContentSprite(name: String, x: Int, y: Int, frameIndex: Int = 0) {
        val sprite = spriteLibrary.getFrame(name, frameIndex) ?: return
        contentCanvas.drawBitmap(sprite, x.toFloat(), y.toFloat(), bitmapPaint)
    }

    private fun drawContentSpriteMirrored(name: String, x: Int, y: Int, frameIndex: Int = 0) {
        val sprite = spriteLibrary.getFrame(name, frameIndex) ?: return
        contentCanvas.drawBitmap(sprite, x.toFloat(), y.toFloat(), bitmapPaint)
    }

    private fun drawCardResultSprite(roll: Int, pressed: Boolean, index: Int, animation: Boolean) {
        val sprite = spriteLibrary.getFrame(slotSprite(roll), if (animation) 1 else 0) ?: return
        val x = if (index == 0) 0 else 16
        contentCanvas.drawBitmap(sprite, x.toFloat(), 0f, bitmapPaint)
        if (pressed) {
            contentCanvas.drawRect(x.toFloat() + 2f, 10f, x.toFloat() + 14f, 14f, lcdFillPaint)
        }
    }

    private fun drawNumberSprite(value: Int, x: Int, y: Int) {
        val str = value.toString()
        for (i in str.indices) {
            drawGlyphChar(str[i].toString(), x + i * 3, y)
        }
    }

    private fun drawGlyphChar(char: String, x: Int, y: Int) {
        drawContentSprite("spr_${char.lowercase()}", x, y)
    }

    private fun drawEvoSequence(snapshot: D3V2PhoneVisualSnapshot, battle: D3V2PhoneBattleSnapshot) {
        drawContentSprite("spr_evo_d3_v1", 0, 0, battle.evoMenu)
    }

    private fun drawFinishDevolve(snapshot: D3V2PhoneVisualSnapshot, battle: D3V2PhoneBattleSnapshot) {
        drawContentSprite(HP_BAR_SPRITE, 0, 0, battle.enemyHp.coerceIn(0, 8))
        drawContentSprite(profile(snapshot.currentChar).battleSpriteForLevel(battle.finishEvo.coerceIn(0, 4)), 8, 0)
    }

    private fun drawBattleFinish(snapshot: D3V2PhoneVisualSnapshot, battle: D3V2PhoneBattleSnapshot) {
        drawContentSprite(HP_BAR_SPRITE, 0, 0, battle.enemyHp.coerceIn(0, 8))
        drawContentSprite(enemySprite(battle.enemyId), 4, 0)
    }

    private fun drawBattleResult(snapshot: D3V2PhoneVisualSnapshot, battle: D3V2PhoneBattleSnapshot) {
        drawContentSprite(FINISH_SPRITE, 0, 0)
    }

    private fun drawMineAttack(snapshot: D3V2PhoneVisualSnapshot, battle: D3V2PhoneBattleSnapshot) {
        val currentSprite = if (battle.currentEvo == 0) attackSprite(snapshot.currentChar) else profile(snapshot.currentChar).battleSpriteForLevel(battle.currentEvo)
        val currentX = if (battle.currentEvo == 0) 16 else 8
        val attackFrame = if (battle.attackAnimation) 1 else 0
        when {
            battle.attackTurn == 0 -> drawContentSprite(currentSprite, currentX, 0, attackFrame)
            battle.attackTurn in 1..17 -> {
                drawContentSprite(currentSprite, currentX, 0, attackFrame)
                val attackX = if (battle.currentEvo == 0) 8 + battle.attackPosX else battle.attackPosX
                drawContentSprite(ATTACK_SPRITE, attackX, 0)
                if (battle.currentEvo != 0) drawContentSprite(ATTACK_SPRITE, attackX, 8)
            }
            battle.attackTurn in 18..34 -> {
                drawContentSprite(enemySprite(battle.enemyId), 0, 0)
                val attackX = 32 + battle.attackPosX
                drawContentSprite(ATTACK_SPRITE, attackX, 0)
                if (battle.currentEvo != 0) drawContentSprite(ATTACK_SPRITE, attackX, 8)
            }
            battle.attackTurn in 35..45 -> {
                val effect = if (battle.boss) ATTACK_SPRITE else ATTACK_SMALL_SPRITE
                drawContentSprite(effect, 0, 0, if (battle.attackAnimation) 1 else 0)
            }
            else -> {
                drawContentSprite(HP_BAR_SPRITE, 0, 0, battle.enemyHp.coerceIn(0, 8))
                drawContentSprite(enemySprite(battle.enemyId), 4, 0)
            }
        }
    }

    private fun drawEnemyAttack(snapshot: D3V2PhoneVisualSnapshot, battle: D3V2PhoneBattleSnapshot) {
        val currentSprite = if (battle.currentEvo == 0) baseSprite(snapshot.currentChar) else profile(snapshot.currentChar).battleSpriteForLevel(battle.currentEvo)
        val currentX = if (battle.currentEvo == 0) 16 else 8
        when {
            battle.attackTurn == 0 -> drawContentSprite(enemySprite(battle.enemyId), 0, 0, if (battle.attackAnimation) 1 else 0)
            battle.attackTurn in 1..17 -> {
                drawContentSprite(enemySprite(battle.enemyId), 0, 0, if (battle.attackAnimation) 1 else 0)
                val projectileX = if (battle.boss) 32 - battle.attackPosX else 24 - battle.attackPosX
                drawContentSpriteMirrored(ATTACK_SPRITE, projectileX, 0)
                if (battle.boss) drawContentSpriteMirrored(ATTACK_SPRITE, projectileX, 8)
            }
            battle.attackTurn in 18..34 -> {
                drawContentSprite(currentSprite, currentX, 0)
                drawContentSpriteMirrored(ATTACK_SPRITE, 32, 0)
            }
            else -> {
                drawContentSprite(HP_BAR_SPRITE, 0, 0, battle.mineHp.coerceIn(0, 8))
                drawContentSprite(baseSprite(snapshot.currentChar), 8, 0)
            }
        }
    }

    private fun renderGlyphBattleHp(snapshot: D3V2PhoneVisualSnapshot, battle: D3V2PhoneBattleSnapshot, frameCounter: Int): Bitmap {
        contentCanvas.drawColor(Color.WHITE)
        drawContentSprite(HP_BAR_SPRITE, 0, 0, battle.enemyHp.coerceIn(0, 8))
        drawContentSprite(enemySprite(battle.enemyId), 4, 0)
        drawContentSprite(HP_BAR_SPRITE, 0, 8, battle.mineHp.coerceIn(0, 8))
        drawContentSprite(baseSprite(snapshot.currentChar), 8, 8)
        return contentBitmap
    }

    private fun finishOrder(currentChar: Int): List<Int> {
        return buildList {
            add(currentChar)
            for (i in D3V2State.D3V2_CHARACTERS.indices) {
                if (i != currentChar) add(i)
            }
        }
    }

    private fun hintText(snapshot: D3V2PhoneVisualSnapshot): String {
        return when (snapshot.screen) {
            "BOOT" -> "Starting..."
            "IDLE" -> "Walk to advance"
            "MENU" -> "Chars / map / eggs"
            "CHARS" -> "Partner viewer"
            "EGGS" -> "Armor egg viewer"
            "BATTLE" -> "Prepare for battle"
            else -> "D3 V2"
        }
    }

    private fun profile(index: Int): D3V2CharacterProfile =
        D3V2State.D3V2_CHARACTERS[index.coerceIn(0, D3V2State.D3V2_CHARACTERS.lastIndex)]

    private fun baseSprite(index: Int): String = profile(index).spriteBase

    private fun attackSprite(index: Int): String = profile(index).spriteAttack

    private fun happySprite(index: Int): String = profile(index).spriteHappy

    private fun defeatSprite(index: Int): String = profile(index).spriteDefeat

    private fun stepSprite(index: Int): String = profile(index).spriteWalk

    private fun enemySprite(index: Int): String =
        D3V2State.D3V2_ENEMIES.getOrElse(index) { D3V2State.D3V2_ENEMIES.first() }.sprite

    private fun slotSprite(index: Int): String {
        val all = listOf(
            "spr_pata", "spr_d3_icon", "spr_tyranomon", "spr_hawk",
            "spr_digimentals", "spr_vegimon", "spr_vee", "spr_toyagumon",
            "spr_gato", "spr_petitmeramon", "spr_armadillo", "spr_tuskmon",
            "spr_yunimon", "spr_monocromon", "spr_digimentals", "spr_airdramon"
        )
        return all.getOrElse(index.coerceAtLeast(0)) { all.first() }
    }
}
