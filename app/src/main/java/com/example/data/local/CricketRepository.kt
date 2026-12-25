package com.example.data.local

import kotlinx.coroutines.flow.Flow

class CricketRepository(private val dao: CricketDao) {
    val bowlers: Flow<List<BowlerEntity>> = dao.observeBowlers()
    val sessions: Flow<List<SessionEntity>> = dao.observeSessions()
    val allDeliveries: Flow<List<DeliveryEntity>> = dao.observeAllDeliveries()

    fun observeDeliveriesForSession(sessionId: Long): Flow<List<DeliveryEntity>> =
        dao.observeDeliveriesForSession(sessionId)

    suspend fun addBowler(bowler: BowlerEntity): Long = dao.insertBowler(bowler)

    suspend fun deleteBowler(bowler: BowlerEntity) = dao.deleteBowler(bowler)

    suspend fun addSession(session: SessionEntity): Long = dao.insertSession(session)

    suspend fun updateSession(session: SessionEntity) = dao.updateSession(session)

    suspend fun deleteSession(sessionId: Long) = dao.deleteSessionById(sessionId)

    suspend fun addDelivery(delivery: DeliveryEntity): Long = dao.insertDelivery(delivery)

    suspend fun deleteDelivery(deliveryId: Long) = dao.deleteDeliveryById(deliveryId)

    suspend fun clearSessionDeliveries(sessionId: Long) = dao.clearSessionDeliveries(sessionId)

    suspend fun seedSampleDataIfEmpty() {
        if (dao.getBowlerCount() > 0) return

        val now = System.currentTimeMillis()
        val arjunId = dao.insertBowler(
            BowlerEntity(
                name = "Arjun Mehta",
                style = "Right-Arm Fast",
                targetSpeedKmh = 141f,
                teamName = "Emerald XI",
            )
        )
        val kabirId = dao.insertBowler(
            BowlerEntity(
                name = "Kabir Rao",
                style = "Left-Arm Pace",
                targetSpeedKmh = 136f,
                teamName = "Emerald XI",
            )
        )
        val devanshId = dao.insertBowler(
            BowlerEntity(
                name = "Devansh Patel",
                style = "Right-Arm Leg Spin",
                targetSpeedKmh = 88f,
                teamName = "Emerald XI",
            )
        )

        val powerplaySessionId = dao.insertSession(
            SessionEntity(
                bowlerId = arjunId,
                title = "Powerplay Spell · Sample",
                opponent = "Titans CC",
                matchType = "T20",
                pitchCondition = PitchCondition.GREEN.name,
                targetPreset = TargetPreset.TOP_OF_OFF.name,
                isSample = true,
                createdAt = now - 3_600_000L * 4,
            )
        )

        val spinSessionId = dao.insertSession(
            SessionEntity(
                bowlerId = devanshId,
                title = "Middle Overs · Sample",
                opponent = "Rovers XI",
                matchType = "ODI",
                pitchCondition = PitchCondition.DRY.name,
                targetPreset = TargetPreset.STUMP_TO_STUMP.name,
                isSample = true,
                createdAt = now - 3_600_000L * 24,
            )
        )

        val deathSessionId = dao.insertSession(
            SessionEntity(
                bowlerId = kabirId,
                title = "Death Overs · Sample",
                opponent = "Strikers CC",
                matchType = "T20",
                pitchCondition = PitchCondition.BALANCED.name,
                targetPreset = TargetPreset.YORKER_BLOCK.name,
                isSample = true,
                createdAt = now - 3_600_000L * 48,
            )
        )

        // Realistic 24-ball pace powerplay spell (Arjun Mehta) — clustered on Top of Off channel
        val arjunBalls = listOf(
            // x, y, speed, outcome, type, hand, note
            Triple(0.37f, 0.44f, 140.2f) to Triple(DeliveryOutcome.DOT, DeliveryType.OUTSWING, "Beaten outside off"),
            Triple(0.39f, 0.42f, 141.5f) to Triple(DeliveryOutcome.DOT, DeliveryType.SEAM_UP, "Tight channel"),
            Triple(0.35f, 0.47f, 142.1f) to Triple(DeliveryOutcome.WICKET, DeliveryType.OUTSWING, "Caught behind!"),
            Triple(0.42f, 0.39f, 139.8f) to Triple(DeliveryOutcome.DOT, DeliveryType.INSWING, "Defended back"),
            Triple(0.31f, 0.50f, 138.9f) to Triple(DeliveryOutcome.FOUR, DeliveryType.OUTSWING, "Flashed through point"),
            Triple(0.41f, 0.45f, 141.8f) to Triple(DeliveryOutcome.ONE, DeliveryType.SEAM_UP, "Dropped to third man"),

            Triple(0.38f, 0.41f, 143.0f) to Triple(DeliveryOutcome.DOT, DeliveryType.OUTSWING, "Sharp nip away"),
            Triple(0.45f, 0.21f, 142.4f) to Triple(DeliveryOutcome.DOT, DeliveryType.YORKER, "Toe-crusher"),
            Triple(0.40f, 0.46f, 140.6f) to Triple(DeliveryOutcome.TWO, DeliveryType.SEAM_UP, "Punched off back foot"),
            Triple(0.33f, 0.64f, 144.2f) to Triple(DeliveryOutcome.DOT, DeliveryType.BOUNCER, "Ducked cleanly"),
            Triple(0.43f, 0.33f, 141.0f) to Triple(DeliveryOutcome.WICKET, DeliveryType.INSWING, "LBW plumb!"),
            Triple(0.55f, 0.56f, 139.2f) to Triple(DeliveryOutcome.FOUR, DeliveryType.STOCK, "Pulled behind square"),

            Triple(0.39f, 0.44f, 139.6f) to Triple(DeliveryOutcome.DOT, DeliveryType.OUTSWING, "Hit high on bat"),
            Triple(0.34f, 0.48f, 140.1f) to Triple(DeliveryOutcome.DOT, DeliveryType.SEAM_UP, "Good bounce"),
            Triple(0.48f, 0.16f, 142.8f) to Triple(DeliveryOutcome.ONE, DeliveryType.YORKER, "Dug out to mid-on"),
            Triple(0.36f, 0.38f, 141.2f) to Triple(DeliveryOutcome.DOT, DeliveryType.OUTSWING, "Played and missed"),
            Triple(0.22f, 0.54f, 137.5f) to Triple(DeliveryOutcome.WIDE, DeliveryType.STOCK, "Strayed wide"),
            Triple(0.44f, 0.43f, 140.9f) to Triple(DeliveryOutcome.ONE, DeliveryType.INSWING, "Clipped to square leg"),

            Triple(0.37f, 0.49f, 138.4f) to Triple(DeliveryOutcome.DOT, DeliveryType.SEAM_UP, "Hard length"),
            Triple(0.47f, 0.25f, 129.0f) to Triple(DeliveryOutcome.WICKET, DeliveryType.SLOWER, "Chipped to mid-off"),
            Triple(0.61f, 0.63f, 137.8f) to Triple(DeliveryOutcome.SIX, DeliveryType.BOUNCER, "Hooked fine"),
            Triple(0.40f, 0.36f, 139.5f) to Triple(DeliveryOutcome.DOT, DeliveryType.OUTSWING, "Solid forward defense"),
            Triple(0.38f, 0.45f, 141.0f) to Triple(DeliveryOutcome.ONE, DeliveryType.SEAM_UP, "Thick edge to deep"),
            Triple(0.49f, 0.14f, 143.6f) to Triple(DeliveryOutcome.DOT, DeliveryType.YORKER, "On the base of off"),
        )

        val deliveriesToInsert = mutableListOf<DeliveryEntity>()
        arjunBalls.forEachIndexed { idx, (coords, meta) ->
            deliveriesToInsert += DeliveryEntity(
                sessionId = powerplaySessionId,
                bowlerId = arjunId,
                pitchX = coords.first,
                pitchY = coords.second,
                speedKmh = coords.third,
                outcome = meta.first.name,
                deliveryType = meta.second.name,
                batterHand = BatterHand.RHB.name,
                note = meta.third,
                createdAt = now - 3_600_000L * 4 + idx * 35_000L,
            )
        }

        // Realistic 18-ball leg-spin spell (Devansh Patel)
        val devanshBalls = listOf(
            Triple(0.46f, 0.31f, 86.2f) to Triple(DeliveryOutcome.DOT, DeliveryType.LEG_SPIN, "Big rip past edge"),
            Triple(0.51f, 0.36f, 87.8f) to Triple(DeliveryOutcome.ONE, DeliveryType.LEG_SPIN, "Swept single"),
            Triple(0.44f, 0.28f, 84.5f) to Triple(DeliveryOutcome.DOT, DeliveryType.GOOGLY, "Deceived in flight"),
            Triple(0.49f, 0.40f, 89.1f) to Triple(DeliveryOutcome.WICKET, DeliveryType.GOOGLY, "Bowled through gate!"),
            Triple(0.57f, 0.52f, 90.4f) to Triple(DeliveryOutcome.FOUR, DeliveryType.STOCK, "Too short, pulled"),
            Triple(0.47f, 0.33f, 86.9f) to Triple(DeliveryOutcome.DOT, DeliveryType.LEG_SPIN, "Smothered"),

            Triple(0.43f, 0.30f, 85.4f) to Triple(DeliveryOutcome.ONE, DeliveryType.LEG_SPIN, "Driven to long-off"),
            Triple(0.50f, 0.24f, 87.1f) to Triple(DeliveryOutcome.DOT, DeliveryType.GOOGLY, "Inside edge to pad"),
            Triple(0.53f, 0.38f, 88.6f) to Triple(DeliveryOutcome.TWO, DeliveryType.LEG_SPIN, "Tucked deep midwicket"),
            Triple(0.48f, 0.19f, 83.8f) to Triple(DeliveryOutcome.SIX, DeliveryType.STOCK, "Lofted straight"),
            Triple(0.45f, 0.34f, 87.4f) to Triple(DeliveryOutcome.DOT, DeliveryType.LEG_SPIN, "Sharp drift"),
            Triple(0.52f, 0.44f, 89.0f) to Triple(DeliveryOutcome.DOT, DeliveryType.GOOGLY, "Top-spinner kicked"),

            Triple(0.46f, 0.29f, 86.5f) to Triple(DeliveryOutcome.WICKET, DeliveryType.LEG_SPIN, "Stumped on drift!"),
            Triple(0.41f, 0.36f, 88.0f) to Triple(DeliveryOutcome.DOT, DeliveryType.LEG_SPIN, "Left outside off"),
            Triple(0.55f, 0.42f, 90.2f) to Triple(DeliveryOutcome.ONE, DeliveryType.STOCK, "Worked to leg"),
            Triple(0.49f, 0.32f, 85.9f) to Triple(DeliveryOutcome.DOT, DeliveryType.GOOGLY, "Tight middle stump"),
            Triple(0.44f, 0.26f, 87.2f) to Triple(DeliveryOutcome.ONE, DeliveryType.LEG_SPIN, "Inside-out drive"),
            Triple(0.47f, 0.35f, 88.4f) to Triple(DeliveryOutcome.DOT, DeliveryType.LEG_SPIN, "Maiden pressure"),
        )
        devanshBalls.forEachIndexed { idx, (coords, meta) ->
            deliveriesToInsert += DeliveryEntity(
                sessionId = spinSessionId,
                bowlerId = devanshId,
                pitchX = coords.first,
                pitchY = coords.second,
                speedKmh = coords.third,
                outcome = meta.first.name,
                deliveryType = meta.second.name,
                batterHand = if (idx % 5 == 0) BatterHand.LHB.name else BatterHand.RHB.name,
                note = meta.third,
                createdAt = now - 3_600_000L * 24 + idx * 40_000L,
            )
        }

        // Realistic 12-ball death overs spell (Kabir Rao) — targeting blockhole/yorker
        val kabirBalls = listOf(
            Triple(0.48f, 0.13f, 137.4f) to Triple(DeliveryOutcome.DOT, DeliveryType.YORKER, "Nailed base of middle"),
            Triple(0.44f, 0.16f, 136.8f) to Triple(DeliveryOutcome.ONE, DeliveryType.YORKER, "Squeezed wide of mid-off"),
            Triple(0.51f, 0.12f, 138.2f) to Triple(DeliveryOutcome.WICKET, DeliveryType.YORKER, "Uprooted leg stump!"),
            Triple(0.42f, 0.32f, 121.6f) to Triple(DeliveryOutcome.DOT, DeliveryType.OFF_CUTTER, "Grip & slow"),
            Triple(0.60f, 0.20f, 135.1f) to Triple(DeliveryOutcome.FOUR, DeliveryType.STOCK, "Low full toss flicked"),
            Triple(0.49f, 0.15f, 137.9f) to Triple(DeliveryOutcome.DOT, DeliveryType.YORKER, "Unhittable"),

            Triple(0.46f, 0.17f, 136.0f) to Triple(DeliveryOutcome.ONE, DeliveryType.YORKER, "Jam into toes"),
            Triple(0.38f, 0.42f, 118.4f) to Triple(DeliveryOutcome.TWO, DeliveryType.SLOWER, "Checked swing"),
            Triple(0.54f, 0.08f, 134.8f) to Triple(DeliveryOutcome.SIX, DeliveryType.YORKER, "Missed yorker, full toss"),
            Triple(0.47f, 0.14f, 138.9f) to Triple(DeliveryOutcome.DOT, DeliveryType.YORKER, "Speared in"),
            Triple(0.52f, 0.19f, 122.5f) to Triple(DeliveryOutcome.WICKET, DeliveryType.OFF_CUTTER, "Caught at deep cover"),
            Triple(0.50f, 0.12f, 137.2f) to Triple(DeliveryOutcome.DOT, DeliveryType.YORKER, "Pinpoint finish"),
        )
        kabirBalls.forEachIndexed { idx, (coords, meta) ->
            deliveriesToInsert += DeliveryEntity(
                sessionId = deathSessionId,
                bowlerId = kabirId,
                pitchX = coords.first,
                pitchY = coords.second,
                speedKmh = coords.third,
                outcome = meta.first.name,
                deliveryType = meta.second.name,
                batterHand = BatterHand.RHB.name,
                note = meta.third,
                createdAt = now - 3_600_000L * 48 + idx * 30_000L,
            )
        }

        dao.insertDeliveries(deliveriesToInsert)
    }
}
