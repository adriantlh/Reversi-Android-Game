package com.example.myapplication

import androidx.compose.runtime.Immutable
import kotlin.random.Random

enum class Disc {
    BLACK,
    WHITE;

    fun opponent(): Disc = if (this == BLACK) WHITE else BLACK
    fun displayName(): String = if (this == BLACK) "Black" else "White"
}

enum class Difficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Balanced"),
    HARD("Strategic")
}

@Immutable
data class Position(val row: Int, val column: Int)

data class ReversiGameState(
    val board: List<List<Disc?>>, // immutable snapshot of the board
    val currentPlayer: Disc,
    val validMoves: Set<Position>,
    val blackCount: Int,
    val whiteCount: Int,
    val isGameOver: Boolean,
    val statusMessage: String
)

fun createInitialGameState(): ReversiGameState {
    val board = MutableList(BOARD_SIZE) { MutableList<Disc?>(BOARD_SIZE) { null } }
    board[3][3] = Disc.WHITE
    board[3][4] = Disc.BLACK
    board[4][3] = Disc.BLACK
    board[4][4] = Disc.WHITE

    val immutableBoard = board.map { it.toList() }
    val validMoves = findValidMoves(immutableBoard, Disc.BLACK)
    val counts = countDiscs(immutableBoard)

    return ReversiGameState(
        board = immutableBoard,
        currentPlayer = Disc.BLACK,
        validMoves = validMoves,
        blackCount = counts.black,
        whiteCount = counts.white,
        isGameOver = false,
        statusMessage = "Black to move"
    )
}

fun makeMove(currentState: ReversiGameState, move: Position): ReversiGameState {
    if (currentState.isGameOver || move !in currentState.validMoves) {
        return currentState
    }

    val workingBoard = deepCopy(currentState.board)
    val flips = collectFlips(workingBoard, currentState.currentPlayer, move)
    if (flips.isEmpty()) {
        return currentState
    }

    workingBoard[move.row][move.column] = currentState.currentPlayer
    flips.forEach { workingBoard[it.row][it.column] = currentState.currentPlayer }

    val nextPlayer = currentState.currentPlayer.opponent()
    val immutableBoard = workingBoard.map { it.toList() }
    val counts = countDiscs(immutableBoard)

    val nextValidMoves = findValidMoves(immutableBoard, nextPlayer)
    if (nextValidMoves.isNotEmpty()) {
        return ReversiGameState(
            board = immutableBoard,
            currentPlayer = nextPlayer,
            validMoves = nextValidMoves,
            blackCount = counts.black,
            whiteCount = counts.white,
            isGameOver = false,
            statusMessage = "${nextPlayer.displayName()} to move"
        )
    }

    val currentPlayerMoves = findValidMoves(immutableBoard, currentState.currentPlayer)
    if (currentPlayerMoves.isNotEmpty()) {
        return ReversiGameState(
            board = immutableBoard,
            currentPlayer = currentState.currentPlayer,
            validMoves = currentPlayerMoves,
            blackCount = counts.black,
            whiteCount = counts.white,
            isGameOver = false,
            statusMessage = "${nextPlayer.displayName()} has no valid moves. ${currentState.currentPlayer.displayName()} plays again."
        )
    }

    val endMessage = when {
        counts.black > counts.white -> "Black wins ${counts.black}-${counts.white}!" 
        counts.white > counts.black -> "White wins ${counts.white}-${counts.black}!"
        else -> "It's a tie at ${counts.black}-${counts.white}!"
    } + " Tap New Game to play again."

    return ReversiGameState(
        board = immutableBoard,
        currentPlayer = currentState.currentPlayer,
        validMoves = emptySet(),
        blackCount = counts.black,
        whiteCount = counts.white,
        isGameOver = true,
        statusMessage = endMessage
    )
}

fun selectAiMove(currentState: ReversiGameState, difficulty: Difficulty): Position? {
    if (currentState.validMoves.isEmpty()) return null
    val moves = currentState.validMoves.toList()
    return when (difficulty) {
        Difficulty.EASY -> moves.random(Random)
        Difficulty.MEDIUM -> moves.maxByOrNull { collectFlips(currentState.board, currentState.currentPlayer, it).size }
            ?: moves.first()
        Difficulty.HARD -> selectStrategicMove(currentState, moves)
    }
}

private fun findValidMoves(board: List<List<Disc?>>, player: Disc): Set<Position> {
    val validMoves = mutableSetOf<Position>()
    for (row in 0 until BOARD_SIZE) {
        for (column in 0 until BOARD_SIZE) {
            if (board[row][column] != null) continue
            val flips = collectFlips(board, player, Position(row, column))
            if (flips.isNotEmpty()) {
                validMoves += Position(row, column)
            }
        }
    }
    return validMoves
}

private fun collectFlips(board: List<List<Disc?>>, player: Disc, move: Position): List<Position> {
    val flips = mutableListOf<Position>()
    for ((dRow, dColumn) in directions) {
        var currentRow = move.row + dRow
        var currentColumn = move.column + dColumn
        val potential = mutableListOf<Position>()

        while (currentRow in 0 until BOARD_SIZE && currentColumn in 0 until BOARD_SIZE) {
            val occupant = board[currentRow][currentColumn]
            if (occupant == null) {
                potential.clear()
                break
            }
            if (occupant == player) {
                flips += potential
                break
            }
            potential += Position(currentRow, currentColumn)
            currentRow += dRow
            currentColumn += dColumn
        }
    }
    return flips
}

private fun deepCopy(board: List<List<Disc?>>): MutableList<MutableList<Disc?>> =
    board.map { it.toMutableList() }.toMutableList()

private fun selectStrategicMove(currentState: ReversiGameState, moves: List<Position>): Position {
    return moves.maxByOrNull { move ->
        val preview = previewBoard(currentState, move)
        if (preview != null) {
            evaluateBoardFor(preview, currentState.currentPlayer)
        } else {
            Int.MIN_VALUE
        }
    } ?: moves.first()
}

private fun previewBoard(currentState: ReversiGameState, move: Position): List<List<Disc?>>? {
    val workingBoard = deepCopy(currentState.board)
    val flips = collectFlips(workingBoard, currentState.currentPlayer, move)
    if (flips.isEmpty()) return null
    workingBoard[move.row][move.column] = currentState.currentPlayer
    flips.forEach { workingBoard[it.row][it.column] = currentState.currentPlayer }
    return workingBoard.map { it.toList() }
}

private fun evaluateBoardFor(board: List<List<Disc?>>, player: Disc): Int {
    var score = 0
    for (row in 0 until BOARD_SIZE) {
        for (column in 0 until BOARD_SIZE) {
            when (board[row][column]) {
                Disc.BLACK -> {
                    val weight = POSITION_WEIGHTS[row][column]
                    if (player == Disc.BLACK) score += weight else score -= weight
                }
                Disc.WHITE -> {
                    val weight = POSITION_WEIGHTS[row][column]
                    if (player == Disc.WHITE) score += weight else score -= weight
                }
                null -> Unit
            }
        }
    }
    return score
}

private data class DiscCount(val black: Int, val white: Int)

private fun countDiscs(board: List<List<Disc?>>): DiscCount {
    var black = 0
    var white = 0
    board.forEach { row ->
        row.forEach { disc ->
            when (disc) {
                Disc.BLACK -> black++
                Disc.WHITE -> white++
                null -> Unit
            }
        }
    }
    return DiscCount(black, white)
}

private val directions = listOf(
    -1 to -1,
    -1 to 0,
    -1 to 1,
    0 to -1,
    0 to 1,
    1 to -1,
    1 to 0,
    1 to 1
)

private const val BOARD_SIZE = 8

private val POSITION_WEIGHTS = arrayOf(
    intArrayOf(100, -20, 10, 5, 5, 10, -20, 100),
    intArrayOf(-20, -50, -2, -2, -2, -2, -50, -20),
    intArrayOf(10, -2, 5, 1, 1, 5, -2, 10),
    intArrayOf(5, -2, 1, 0, 0, 1, -2, 5),
    intArrayOf(5, -2, 1, 0, 0, 1, -2, 5),
    intArrayOf(10, -2, 5, 1, 1, 5, -2, 10),
    intArrayOf(-20, -50, -2, -2, -2, -2, -50, -20),
    intArrayOf(100, -20, 10, 5, 5, 10, -20, 100)
)
