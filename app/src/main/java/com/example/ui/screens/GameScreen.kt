package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val BOARD_SIZE = 5
private val WalletCell = 0 to 2
private val CoinCells = setOf(0 to 0, 1 to 3, 2 to 4, 3 to 1, 4 to 3)

@Composable
fun GameScreen() {
    var playerRow by remember { mutableIntStateOf(4) }
    var playerColumn by remember { mutableIntStateOf(2) }
    var collectedCoins by remember { mutableStateOf(emptySet<Pair<Int, Int>>()) }
    var steps by remember { mutableIntStateOf(0) }
    var foundWallet by remember { mutableStateOf(false) }

    fun move(rowDelta: Int, columnDelta: Int) {
        if (foundWallet) return
        val nextRow = (playerRow + rowDelta).coerceIn(0, BOARD_SIZE - 1)
        val nextColumn = (playerColumn + columnDelta).coerceIn(0, BOARD_SIZE - 1)
        if (nextRow == playerRow && nextColumn == playerColumn) return

        playerRow = nextRow
        playerColumn = nextColumn
        steps += 1
        val nextCell = nextRow to nextColumn
        if (nextCell in CoinCells) collectedCoins = collectedCoins + nextCell
        if (nextCell == WalletCell) foundWallet = true
    }

    fun restart() {
        playerRow = 4
        playerColumn = 2
        collectedCoins = emptySet()
        steps = 0
        foundWallet = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1FAF3))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "SIMON",
            color = Color(0xFF075C35),
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 4.sp
        )
        Text(
            text = "رحلة المحفظة الخضراء",
            color = Color(0xFF103D27),
            fontSize = 25.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "عاون المستكشف يلقى المحفظة الضايعة وسط الغابة!",
            color = Color(0xFF52715E),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatChip(label = "العملات", value = "${collectedCoins.size} / ${CoinCells.size}")
            StatChip(label = "الخطوات", value = steps.toString())
        }

        Spacer(Modifier.height(18.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFD9F1DF)),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "الغابة الخضراء",
                    color = Color(0xFF17643D),
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                for (row in 0 until BOARD_SIZE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (column in 0 until BOARD_SIZE) {
                            val cell = row to column
                            val isPlayer = playerRow == row && playerColumn == column
                            val isWallet = cell == WalletCell
                            val hasCoin = cell in CoinCells && cell !in collectedCoins
                            val symbol = when {
                                isPlayer -> "🧑‍🌾"
                                isWallet && !foundWallet -> "👛"
                                hasCoin -> "🪙"
                                cell in collectedCoins -> "🌱"
                                else -> "🌳"
                            }
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        if (isPlayer) Color(0xFF8BE0A5)
                                        else Color(0xFFBDE6C6)
                                    )
                                    .clickable {
                                        val distance = kotlin.math.abs(row - playerRow) +
                                            kotlin.math.abs(column - playerColumn)
                                        if (distance == 1) {
                                            move(row - playerRow, column - playerColumn)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = symbol, fontSize = 25.sp)
                            }
                        }
                    }
                    if (row != BOARD_SIZE - 1) Spacer(Modifier.height(5.dp))
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "ضغط على الخانة اللي حداك أو استعمل الأسهم",
                    color = Color(0xFF37664A),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        if (foundWallet) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFB8EBC7))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎉 لقيتي المحفظة!", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF075C35))
                    Text("جمعتي ${collectedCoins.size} عملات فـ $steps خطوات.", color = Color(0xFF245B3B))
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { restart() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087A45))
                    ) { Text("عاود المغامرة") }
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MoveButton(text = "↑", onClick = { move(-1, 0) })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MoveButton(text = "←", onClick = { move(0, -1) })
                    Spacer(Modifier.width(16.dp))
                    MoveButton(text = "↓", onClick = { move(1, 0) })
                    Spacer(Modifier.width(16.dp))
                    MoveButton(text = "→", onClick = { move(0, 1) })
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Surface(
            color = Color(0xFFE4F5E8),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = "هدفك: وصل للمحفظة وجمع العملات اللي تلقاها فالطريق.",
                modifier = Modifier.fillMaxWidth().padding(13.dp),
                color = Color(0xFF315C40),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Surface(color = Color(0xFFDDF2E2), shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = Color(0xFF41664E), fontSize = 13.sp)
            Spacer(Modifier.width(7.dp))
            Text(value, color = Color(0xFF075C35), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun MoveButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(54.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087A45))
    ) {
        Text(text, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}
