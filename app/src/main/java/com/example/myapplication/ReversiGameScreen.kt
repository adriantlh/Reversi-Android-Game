package com.example.myapplication

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun ReversiGameScreen(modifier: Modifier = Modifier) {
    var humanDisc by remember { mutableStateOf(Disc.BLACK) }
    var difficulty by remember { mutableStateOf(Difficulty.MEDIUM) }
    var gameHistory by remember { mutableStateOf(listOf(createInitialGameState())) }
    val gameState = gameHistory.last()
    val canUndo = gameHistory.size > 1

    LaunchedEffect(gameState, humanDisc, difficulty) {
        if (!gameState.isGameOver && gameState.currentPlayer != humanDisc && gameState.validMoves.isNotEmpty()) {
            val snapshot = gameState
            val aiMove = selectAiMove(snapshot, difficulty)
            if (aiMove != null) {
                delay(350)
                val current = gameHistory.last()
                if (!current.isGameOver && current.currentPlayer == snapshot.currentPlayer && current.validMoves.isNotEmpty()) {
                    val updated = makeMove(current, aiMove)
                    if (updated != current) {
                        gameHistory = gameHistory + updated
                    }
                }
            }
        }
    }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "You: ${humanDisc.displayName()}  •  Computer: ${humanDisc.opponent().displayName()} (${difficulty.displayName})",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            PlayerSelectionRow(
                selectedDisc = humanDisc,
                onSelection = { selection ->
                    if (selection != humanDisc) {
                        humanDisc = selection
                        gameHistory = listOf(createInitialGameState())
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            DifficultySelectionRow(
                selectedDifficulty = difficulty,
                onSelection = { difficulty = it }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = gameState.statusMessage,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            ScoreRow(
                blackScore = gameState.blackCount,
                whiteScore = gameState.whiteCount
            )
            Spacer(modifier = Modifier.height(24.dp))
            val isHumanTurn = gameState.currentPlayer == humanDisc
            ReversiBoard(
                board = gameState.board,
                validMoves = if (isHumanTurn) gameState.validMoves else emptySet(),
                isGameOver = gameState.isGameOver,
                isHumanTurn = isHumanTurn,
                onCellSelected = { row, column ->
                    val updated = makeMove(gameState, Position(row, column))
                    if (updated != gameState) {
                        gameHistory = gameHistory + updated
                    }
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OutlinedButton(onClick = {
                    if (canUndo) {
                        gameHistory = gameHistory.dropLast(1)
                    }
                }, enabled = canUndo) {
                    Text(text = "Undo")
                }
                Button(onClick = { gameHistory = listOf(createInitialGameState()) }) {
                    Text(text = "New Game")
                }
            }
        }
    }
}

@Composable
private fun ReversiBoard(
    board: List<List<Disc?>>, 
    validMoves: Set<Position>,
    isGameOver: Boolean,
    isHumanTurn: Boolean,
    onCellSelected: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BoardFrame)
        ) {
            board.forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    row.forEachIndexed { columnIndex, disc ->
                        val isValidMove = validMoves.contains(Position(rowIndex, columnIndex))
                        BoardCell(
                            rowIndex = rowIndex,
                            columnIndex = columnIndex,
                            disc = disc,
                            isValidMove = isValidMove,
                            enabled = isValidMove && !isGameOver && isHumanTurn,
                            onClick = { onCellSelected(rowIndex, columnIndex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.BoardCell(
    rowIndex: Int,
    columnIndex: Int,
    disc: Disc?,
    isValidMove: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxSize()
            .padding(2.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(cellBackgroundFor(rowIndex, columnIndex, isValidMove))
            .border(
                width = 1.dp,
                color = Color.Black.copy(alpha = 0.1f),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        CellContents(disc = disc, isValidMove = isValidMove)
    }
}

@Composable
private fun BoxScope.CellContents(disc: Disc?, isValidMove: Boolean) {
    Canvas(modifier = Modifier
        .fillMaxSize()
        .padding(12.dp)) {
        when (disc) {
            Disc.BLACK -> {
                drawCircle(color = Color.Black)
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = size.minDimension / 2.4f,
                    style = Stroke(width = size.minDimension / 24f)
                )
            }
            Disc.WHITE -> {
                drawCircle(color = Color.White)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.15f),
                    radius = size.minDimension / 2.4f,
                    style = Stroke(width = size.minDimension / 30f)
                )
            }
            null -> {
                if (isValidMove) {
                    drawCircle(
                        color = HighlightColor,
                        radius = size.minDimension / 8f
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(blackScore: Int, whiteScore: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ScoreBadge(label = "Black", score = blackScore, discColor = Color.Black)
        ScoreBadge(label = "White", score = whiteScore, discColor = Color.White)
    }
}

@Composable
private fun ScoreBadge(label: String, score: Int, discColor: Color) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                drawCircle(color = discColor)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$label $score",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun cellBackgroundFor(row: Int, column: Int, isHighlighted: Boolean): Color {
    val baseColor = if ((row + column) % 2 == 0) BoardDark else BoardLight
    return if (isHighlighted) BoardHighlight else baseColor
}

@Composable
private fun PlayerSelectionRow(selectedDisc: Disc, onSelection: (Disc) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        SelectionButton(
            text = "Play as Black",
            selected = selectedDisc == Disc.BLACK,
            onClick = { onSelection(Disc.BLACK) }
        )
        SelectionButton(
            text = "Play as White",
            selected = selectedDisc == Disc.WHITE,
            onClick = { onSelection(Disc.WHITE) }
        )
    }
}

@Composable
private fun DifficultySelectionRow(selectedDifficulty: Difficulty, onSelection: (Difficulty) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Difficulty.values().forEach { option ->
            SelectionButton(
                text = option.displayName,
                selected = option == selectedDifficulty,
                onClick = { onSelection(option) }
            )
        }
    }
}

@Composable
private fun SelectionButton(text: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, colors = ButtonDefaults.buttonColors()) {
            Text(text = text)
        }
    } else {
        OutlinedButton(onClick = onClick) {
            Text(text = text)
        }
    }
}

private val BoardFrame = Color(0xFF1B5E20)
private val BoardDark = Color(0xFF1E7A39)
private val BoardLight = Color(0xFF2E8A3D)
private val BoardHighlight = Color(0xFF388E3C)
private val HighlightColor = Color(0xB3FFEB3B)
