package com.workbuddy.ledger.feature.statistics

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.ui.theme.ExpenseRed
import com.workbuddy.ledger.core.ui.theme.IncomeGreen
import com.workbuddy.ledger.domain.model.AccountStat
import com.workbuddy.ledger.domain.model.CategoryStat
import com.workbuddy.ledger.domain.model.StatisticsPeriod
import com.workbuddy.ledger.domain.model.TransactionType
import com.workbuddy.ledger.domain.model.TrendPoint
import java.time.format.DateTimeFormatter
import java.util.Locale

private val chartColors = listOf(
    Color(0xFF527A6C), Color(0xFFD9A441), Color(0xFF477FA8), Color(0xFF876C9B),
    Color(0xFFC77955), Color(0xFF5E9187), Color(0xFF9B8460), Color(0xFF6E7DA8),
)

@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val title = if (state.period == StatisticsPeriod.MONTH) {
        state.anchor.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA))
    } else "${state.anchor.year}年"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("统计", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("看见趋势，也更懂自己", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = state.period == StatisticsPeriod.MONTH,
                    onClick = { viewModel.setPeriod(StatisticsPeriod.MONTH) },
                    label = { Text("月度") },
                )
                Spacer(Modifier.size(8.dp))
                FilterChip(
                    selected = state.period == StatisticsPeriod.YEAR,
                    onClick = { viewModel.setPeriod(StatisticsPeriod.YEAR) },
                    label = { Text("年度") },
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = viewModel::previous) { Icon(Icons.Rounded.ChevronLeft, "上一期") }
                Text(title, style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = viewModel::next) { Icon(Icons.Rounded.ChevronRight, "下一期") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OverviewAmount("收入", state.data.incomeCents, IncomeGreen, Modifier.weight(1f))
                OverviewAmount("支出", state.data.expenseCents, ExpenseRed, Modifier.weight(1f))
            }
        }
        item {
            Text(
                "支出较上期 ${comparison(state.data.expenseCents, state.data.previousExpenseCents)} · 收入较上期 ${comparison(state.data.incomeCents, state.data.previousIncomeCents)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { TrendCard(state.data.trend) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("分类构成", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                FilterChip(
                    selected = state.categoryType == TransactionType.EXPENSE,
                    onClick = { viewModel.setCategoryType(TransactionType.EXPENSE); selectedCategory = null },
                    label = { Text("支出") },
                )
                Spacer(Modifier.size(8.dp))
                FilterChip(
                    selected = state.categoryType == TransactionType.INCOME,
                    onClick = { viewModel.setCategoryType(TransactionType.INCOME); selectedCategory = null },
                    label = { Text("收入") },
                )
            }
        }
        item {
            CategoryCard(
                categories = state.data.categories,
                selectedCategory = selectedCategory,
                onCategoryClick = { selectedCategory = if (selectedCategory == it) null else it },
            )
        }
        selectedCategory?.let { categoryId ->
            val records = state.data.records.filter {
                it.categoryId == categoryId && it.type == state.categoryType
            }.sortedByDescending { it.occurredOn }
            item { Text("分类明细 · ${records.size} 笔", style = MaterialTheme.typography.titleLarge) }
            items(records, key = { it.id }) { record ->
                Card {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(record.note.ifBlank { "无备注" })
                            Text(record.occurredOn.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(Money.format(record.amountCents, true), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item { Text("账户维度", style = MaterialTheme.typography.titleLarge) }
        item { AccountCard(state.data.accounts) }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun OverviewAmount(label: String, amount: Long, color: Color, modifier: Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(18.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(Money.format(amount, true), style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TrendCard(points: List<TrendPoint>) {
    Card {
        Column(Modifier.padding(18.dp)) {
            Text("收支趋势", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Row {
                Legend("收入", IncomeGreen)
                Spacer(Modifier.size(16.dp))
                Legend("支出", ExpenseRed)
            }
            Spacer(Modifier.height(18.dp))
            val maxValue = points.maxOfOrNull { maxOf(it.incomeCents, it.expenseCents) }?.coerceAtLeast(1L) ?: 1L
            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = .5f)
            Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                val left = 12.dp.toPx()
                val right = size.width - 12.dp.toPx()
                val top = 8.dp.toPx()
                val bottom = size.height - 12.dp.toPx()
                repeat(4) { index ->
                    val y = top + (bottom - top) * index / 3
                    drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
                }
                if (points.isNotEmpty()) {
                    fun xAt(index: Int) = if (points.size == 1) (left + right) / 2 else left + (right - left) * index / (points.size - 1)
                    fun yAt(value: Long) = bottom - (bottom - top) * (value.toDouble() / maxValue).toFloat()
                    listOf(
                        points.map { Offset(0f, it.incomeCents.toFloat()) } to IncomeGreen,
                        points.map { Offset(0f, it.expenseCents.toFloat()) } to ExpenseRed,
                    ).forEachIndexed { seriesIndex, pair ->
                        val path = Path()
                        pair.first.forEachIndexed { index, _ ->
                            val value = if (seriesIndex == 0) points[index].incomeCents else points[index].expenseCents
                            val x = xAt(index)
                            val y = yAt(value)
                            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            drawCircle(pair.second, radius = 3.dp.toPx(), center = Offset(x, y))
                        }
                        drawPath(path, pair.second, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                points.forEach { point ->
                    Text(point.label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.size(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CategoryCard(
    categories: List<CategoryStat>,
    selectedCategory: String?,
    onCategoryClick: (String?) -> Unit,
) {
    Card {
        Column(Modifier.padding(18.dp)) {
            if (categories.isEmpty()) {
                Text("当前周期还没有分类数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val surface = MaterialTheme.colorScheme.surface
                Canvas(Modifier.size(150.dp)) {
                    val stroke = 20.dp.toPx()
                    var start = -90f
                    categories.forEachIndexed { index, item ->
                        val sweep = item.ratio * 360f
                        drawArc(
                            color = chartColors[index % chartColors.size],
                            startAngle = start,
                            sweepAngle = (sweep - 2f).coerceAtLeast(0f),
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                        start += sweep
                    }
                    drawCircle(surface, radius = (size.minDimension - stroke * 2) / 2)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("共 ${categories.size} 类", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Money.format(categories.sumOf { it.amountCents }), style = MaterialTheme.typography.titleLarge)
                }
            }
            Spacer(Modifier.height(18.dp))
            categories.forEachIndexed { index, category ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onCategoryClick(category.categoryId) }
                        .background(
                            if (selectedCategory == category.categoryId) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent,
                            MaterialTheme.shapes.small,
                        ).padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).background(chartColors[index % chartColors.size], CircleShape))
                    Text(category.name, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                    Text("${(category.ratio * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(12.dp))
                    Text(Money.format(category.amountCents), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AccountCard(accounts: List<AccountStat>) {
    Card {
        Column(Modifier.padding(18.dp)) {
            if (accounts.isEmpty()) {
                Text("暂无账户收支数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            val max = accounts.maxOf { maxOf(it.expenseCents, it.incomeCents) }.coerceAtLeast(1L)
            accounts.forEach { account ->
                Text(account.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)) {
                    Box(
                        Modifier.fillMaxWidth((account.expenseCents.toDouble() / max).toFloat()).height(8.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "支出 ${Money.format(account.expenseCents, true)} · 收入 ${Money.format(account.incomeCents, true)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

private fun comparison(current: Long, previous: Long): String = when {
    previous == 0L && current == 0L -> "持平"
    previous == 0L -> "新增"
    else -> {
        val change = (current - previous).toDouble() / previous * 100
        "${if (change >= 0) "+" else ""}${String.format(Locale.CHINA, "%.1f", change)}%"
    }
}
