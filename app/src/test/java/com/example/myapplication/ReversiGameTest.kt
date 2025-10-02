package com.example.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ReversiGameTest {

    @Test
    fun createInitialGameState_setsUpStandardOpening() {
        val state = createInitialGameState()

        assertEquals(Disc.BLACK, state.currentPlayer)
        assertEquals("Black to move", state.statusMessage)
        assertEquals(4, state.blackCount + state.whiteCount)
        assertEquals(2, state.blackCount)
        assertEquals(2, state.whiteCount)

        val expectedMoves = setOf(
            Position(2, 3),
            Position(3, 2),
            Position(4, 5),
            Position(5, 4)
        )
        assertEquals(expectedMoves, state.validMoves)

        state.board.forEach { row ->
            assertEquals(8, row.size)
        }
        assertEquals(8, state.board.size)
    }

    @Test
    fun makeMove_flipsCapturedLineAndAdvancesTurn() {
        val initial = createInitialGameState()
        val nextState = makeMove(initial, Position(2, 3))

        assertNotSame(initial, nextState)
        assertEquals(Disc.WHITE, nextState.currentPlayer)
        assertEquals(4, nextState.blackCount)
        assertEquals(1, nextState.whiteCount)
        assertEquals(Disc.BLACK, nextState.board[2][3])
        assertEquals(Disc.BLACK, nextState.board[3][3])
        assertEquals("White to move", nextState.statusMessage)
    }

    @Test
    fun makeMove_rejectsInvalidSelection() {
        val initial = createInitialGameState()
        val result = makeMove(initial, Position(0, 0))

        assertSame(initial, result)
    }

    @Test
    fun selectAiMove_returnsNullWhenNoMoves() {
        val initial = createInitialGameState().copy(validMoves = emptySet())

        val move = selectAiMove(initial, Difficulty.EASY)

        assertNull(move)
    }

    @Test
    fun selectAiMove_hardPrefersCorners() {
        val board = List(8) { MutableList<Disc?>(8) { null } }
        board[0][1] = Disc.WHITE
        board[0][2] = Disc.WHITE
        board[0][3] = Disc.BLACK
        board[1][0] = Disc.WHITE
        board[1][1] = Disc.WHITE
        board[1][2] = Disc.WHITE
        board[1][3] = Disc.BLACK
        board[2][0] = Disc.BLACK
        board[2][1] = Disc.WHITE
        board[2][3] = Disc.WHITE
        board[3][1] = Disc.BLACK
        board[3][2] = Disc.WHITE
        board[3][3] = Disc.BLACK

        val immutableBoard = board.map { it.toList() }
        val state = ReversiGameState(
            board = immutableBoard,
            currentPlayer = Disc.BLACK,
            validMoves = setOf(Position(0, 0), Position(2, 2)),
            blackCount = 5,
            whiteCount = 8,
            isGameOver = false,
            statusMessage = "Black to move"
        )

        val move = selectAiMove(state, Difficulty.HARD)

        assertEquals(Position(0, 0), move)
    }

    @Test
    fun selectAiMove_easyPicksAnyValidMove() {
        val state = createInitialGameState()

        repeat(5) {
            val move = selectAiMove(state, Difficulty.EASY)
            if (move != null) {
                assertTrue(state.validMoves.contains(move))
            }
        }
    }
}
