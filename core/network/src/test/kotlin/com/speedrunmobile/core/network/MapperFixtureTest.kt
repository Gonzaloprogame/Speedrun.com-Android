package com.speedrunmobile.core.network

import com.speedrunmobile.core.model.CategoryType
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.network.dto.DataEnvelope
import com.speedrunmobile.core.network.dto.GameDto
import com.speedrunmobile.core.network.dto.LeaderboardDto
import com.speedrunmobile.core.network.dto.PagedEnvelope
import com.speedrunmobile.core.network.dto.RunDto
import com.speedrunmobile.core.network.dto.UserDto
import com.speedrunmobile.core.network.mapper.toDetail
import com.speedrunmobile.core.network.mapper.toModel
import com.speedrunmobile.core.network.mapper.toPage
import com.speedrunmobile.core.network.mapper.toSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixtures are real (trimmed) responses captured from https://www.speedrun.com/api/v1. */
class MapperFixtureTest {
    private fun fixture(name: String) =
        requireNotNull(javaClass.classLoader!!.getResource("fixtures/$name")).readText()

    @Test fun gameWithEmbeds() {
        val dto = NetworkJson.json.decodeFromString(DataEnvelope.serializer(GameDto.serializer()), fixture("game.json")).data
        val game = dto.toModel()
        assertEquals("o1y9wo6q", game.id)
        assertEquals("Super Mario 64", game.name)
        assertTrue(game.ruleset.showMilliseconds)
        assertEquals(TimingMethod.REALTIME, game.ruleset.defaultTime)
        assertEquals("Nintendo 64", game.platforms.first().name)
        assertTrue(game.platformIds.isNotEmpty())
        assertTrue(game.moderators.isNotEmpty())
        assertEquals(4, game.categories.size)
        assertTrue(game.categories.any { it.type == CategoryType.PER_LEVEL })
        assertEquals(3, game.levels.size)
        val variable = game.variables.first()
        assertTrue(variable.values.isNotEmpty())
        assertNotNull(game.coverUrl)
    }

    @Test fun leaderboardWithEmbeddedPlayers() {
        val dto = NetworkJson.json.decodeFromString(DataEnvelope.serializer(LeaderboardDto.serializer()), fixture("leaderboard.json")).data
        val lb = dto.toModel()
        assertEquals("o1y9wo6q", lb.gameId)
        assertEquals("7dgrrxk4", lb.categoryId)
        assertNull(lb.levelId)
        assertTrue(lb.entries.isNotEmpty())
        assertEquals(1, lb.entries.first().place)
        val first = lb.entries.first().run
        assertTrue(first.times.primaryMillis > 0)
        assertEquals(RunStatusType.VERIFIED, first.status.type)
        val userRef = first.players.first() as PlayerRef.UserRef
        assertNotNull(lb.players[userRef.id])
        assertTrue(lb.platforms.isNotEmpty())
        assertTrue(lb.variables.isNotEmpty())
    }

    @Test fun runsWithEmbeddedGameCategoryPlayers() {
        val env = NetworkJson.json.decodeFromString(PagedEnvelope.serializer(RunDto.serializer()), fixture("runs.json"))
        val page = env.toPage(0) { it.toDetail() }
        assertTrue(page.hasNext)
        val detail = page.items.first()
        assertEquals("o1y9wo6q", detail.run.gameId)
        assertNotNull(detail.game)
        assertNotNull(detail.category)
        assertTrue(detail.run.categoryId.isNotEmpty())
        assertTrue(detail.players.isNotEmpty())
        assertTrue(detail.players.first() is Player.Registered || detail.players.first() is Player.Guest)
    }

    @Test fun usersAndSearch() {
        val users = NetworkJson.json.decodeFromString(PagedEnvelope.serializer(UserDto.serializer()), fixture("users.json"))
        val user = users.data.first().toModel()
        assertEquals("cheese", user.name)
        assertEquals("Spain", user.countryName)
        val games = NetworkJson.json.decodeFromString(PagedEnvelope.serializer(GameDto.serializer()), fixture("search.json"))
        assertEquals("Super Mario 64", games.data.first().toSummary().name)
    }
}
