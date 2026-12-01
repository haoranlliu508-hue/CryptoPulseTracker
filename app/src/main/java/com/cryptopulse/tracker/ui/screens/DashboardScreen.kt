package com.cryptopulse.tracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cryptopulse.tracker.data.model.*
import com.cryptopulse.tracker.ui.theme.*
import com.cryptopulse.tracker.ui.viewmodel.TrackerViewModel
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

private val PRESET_COINS = listOf("BTC", "ETH", "SOL", "XRP", "DOGE", "BNB", "ADA", "AVAX")
private val PERIODS = listOf("5m", "1H", "1D")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: TrackerViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val pollingSec by vm.pollingIntervalSec.collectAsState()
    var searchText by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("实时行情", "爆仓监控", "多空人数", "资金流向")

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                title = {
                    Column {
                        Text(
                            text = "CryptoPulse · ${state.symbol}",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        val timeStr = if (state.lastUpdatedMs > 0) {
                            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(state.lastUpdatedMs))
                        } else "--:--:--"
                        Text(
                            text = "更新: $timeStr · 自动刷新 ${if (pollingSec > 0) "${pollingSec}s" else "暂停"}",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                },
                actions = {
                    TextButton(onClick = {
                        val next = when (pollingSec) {
                            3 -> 5
                            5 -> 10
                            10 -> 0
                            else -> 3
                        }
                        vm.setPollingInterval(next)
                    }) {
                        Text(
                            text = if (pollingSec > 0) "${pollingSec}s" else "暂停",
                            color = AccentGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = { vm.refreshNow() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新", tint = TextPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
        ) {
            // Search & Quick Coin Selector
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it.uppercase() },
                placeholder = { Text("输入币种代码查询 (如 BTC, ETH, PEPE)", color = TextMuted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (searchText.isNotBlank()) {
                        vm.selectSymbol(searchText)
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentGold,
                    unfocusedBorderColor = DividerDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PRESET_COINS.forEach { coin ->
                    val active = state.symbol == coin
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) AccentGold else CardSurface)
                            .clickable {
                                searchText = ""
                                vm.selectSymbol(coin)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = coin,
                            color = if (active) BgDark else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                PERIODS.forEach { p ->
                    val active = state.period == p
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (active) AccentBlue else DividerDark, RoundedCornerShape(8.dp))
                            .background(if (active) AccentBlue.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable { vm.selectPeriod(p) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = p,
                            color = if (active) AccentBlue else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CardSurface,
                contentColor = AccentGold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp))
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == idx) AccentGold else TextMuted
                            )
                        }
                    )
                }
            }

            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    color = AccentGold,
                    trackColor = DividerDark
                )
            }

            Spacer(Modifier.height(10.dp))

            when (selectedTab) {
                0 -> TickerTab(state.tickers)
                1 -> LiquidationTab(state.liquidationSummary)
                2 -> LongShortTab(state.longShortMetrics, state.period)
                3 -> CapitalFlowTab(state.capitalFlowMetrics, state.period)
            }
        }
    }
}

@Composable
private fun TickerTab(tickers: List<ExchangeTicker>) {
    val validPrices = tickers.mapNotNull { it.lastPrice.takeIf { p -> p > 0 } }
    val spreadPct = if (validPrices.size >= 2) {
        val min = validPrices.min()
        val max = validPrices.max()
        ((max - min) / min) * 100.0
    } else null

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (spreadPct != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurfaceAlt),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("跨所价差 (Spread)", color = TextMuted, fontSize = 13.sp)
                        Text(
                            text = String.format(Locale.US, "%.4f%%", spreadPct),
                            color = AccentGold,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
        items(tickers) { t ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(t.exchange, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(t.pair, color = TextMuted, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (t.lastPrice > 0) "$${formatPrice(t.lastPrice)}" else "--",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 18.sp
                            )
                            t.change24hPercent?.let { chg ->
                                val c = if (chg >= 0) BullGreen else BearRed
                                Text(
                                    text = String.format(Locale.US, "%+.2f%%", chg),
                                    color = c,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = DividerDark)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricMini("买一 Bid", if (t.bidPrice > 0) formatPrice(t.bidPrice) else "--")
                        MetricMini("卖一 Ask", if (t.askPrice > 0) formatPrice(t.askPrice) else "--")
                        MetricMini("24H额", t.volume24hQuote?.let { formatCompactUsd(it) } ?: "--")
                    }
                    t.error?.let { err ->
                        Spacer(Modifier.height(6.dp))
                        Text("请求异常: $err", color = BearRed, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidationTab(summary: LiquidationSummary?) {
    if (summary == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无爆仓数据", color = TextMuted)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("全网合约爆仓统计", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricMini("多单爆仓", formatCompactUsd(summary.longLiqUsd24h), BearRed)
                        MetricMini("空单爆仓", formatCompactUsd(summary.shortLiqUsd24h), BullGreen)
                        MetricMini("总爆仓额", formatCompactUsd(summary.totalLiqUsd24h), AccentGold)
                    }
                    Spacer(Modifier.height(10.dp))
                    val longRatio = if (summary.totalLiqUsd24h > 0) {
                        (summary.longLiqUsd24h / summary.totalLiqUsd24h).toFloat().coerceIn(0.05f, 0.95f)
                    } else 0.5f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    ) {
                        Box(Modifier.weight(longRatio).fillMaxHeight().background(BearRed))
                        Box(Modifier.weight(1f - longRatio).fillMaxHeight().background(BullGreen))
                    }
                }
            }
        }
        item {
            Text(
                text = "实时爆仓明细 (爆仓价格 & 强平数量)",
                color = TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        items(summary.events) { ev ->
            val isLongLiq = ev.side == "LONG_LIQ"
            val sideColor = if (isLongLiq) BearRed else BullGreen
            val sideText = if (isLongLiq) "多单爆仓" else "空单爆仓"
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ev.timestampMs))
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(sideColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(sideText, color = sideColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(ev.exchange, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${ev.symbol} · $timeStr", color = TextMuted, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "爆仓价 $${formatPrice(ev.liqPrice)}",
                            color = AccentGold,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "数量 ${formatQty(ev.quantity)} (${formatCompactUsd(ev.usdValue)})",
                            color = TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LongShortTab(metrics: LongShortMetrics?, period: String) {
    if (metrics == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无多空人数数据", color = TextMuted)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("全网多空人数占比 ($period)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    val longPct = metrics.primaryLongPct.toFloat().coerceIn(5f, 95f)
                    val shortPct = 100f - longPct
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "看多 %.1f%%", longPct),
                            color = BullGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = String.format(Locale.US, "看空 %.1f%%", shortPct),
                            color = BearRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        Box(Modifier.weight(longPct).fillMaxHeight().background(BullGreen))
                        Box(Modifier.weight(shortPct).fillMaxHeight().background(BearRed))
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("交易所多空人数比明细", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    RatioRow("OKX 全账户多空人数比", metrics.okxAllAccountRatio)
                    RatioRow("OKX 精英交易员多空比", metrics.okxTopTraderRatio)
                    RatioRow("Gate.io 账户多空比", metrics.gateAccountRatio)
                    RatioRow("Gate.io 主动买卖多空比", metrics.gateTakerRatio)
                    RatioRow("Gate.io 大户多空比", metrics.gateTopTraderRatio)
                }
            }
        }
        if (metrics.historyRatios.size >= 2) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("多空比趋势 ($period)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        SparklineChart(
                            values = metrics.historyRatios,
                            lineColor = AccentGold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapitalFlowTab(flow: CapitalFlowMetrics?, period: String) {
    if (flow == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无资金流向数据", color = TextMuted)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            FlowSectionCard(
                title = "现货主动资金流向 ($period · OKX Spot)",
                buyUsd = flow.spotBuyVolumeUsd,
                sellUsd = flow.spotSellVolumeUsd,
                netUsd = flow.spotNetInflowUsd,
                history = flow.spotFlowHistory
            )
        }
        item {
            FlowSectionCard(
                title = "合约主动资金流向 ($period · OKX Contracts)",
                buyUsd = flow.futuresBuyVolumeUsd,
                sellUsd = flow.futuresSellVolumeUsd,
                netUsd = flow.futuresNetInflowUsd,
                history = flow.futuresFlowHistory
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurfaceAlt),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gate.io 合约未平仓总价值 (OI)", color = TextMuted, fontSize = 13.sp)
                    Text(
                        text = formatCompactUsd(flow.openInterestUsd),
                        color = AccentBlue,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowSectionCard(
    title: String,
    buyUsd: Double,
    sellUsd: Double,
    netUsd: Double,
    history: List<Double>
) {
    val netColor = if (netUsd >= 0) BullGreen else BearRed
    val total = buyUsd + sellUsd
    val buyWeight = if (total > 0) (buyUsd / total).toFloat().coerceIn(0.05f, 0.95f) else 0.5f
    Card(
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricMini("主动买入", formatCompactUsd(buyUsd), BullGreen)
                MetricMini("主动卖出", formatCompactUsd(sellUsd), BearRed)
                MetricMini("净流入", formatSignedUsd(netUsd), netColor)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            ) {
                Box(Modifier.weight(buyWeight).fillMaxHeight().background(BullGreen))
                Box(Modifier.weight(1f - buyWeight).fillMaxHeight().background(BearRed))
            }
            if (history.size >= 2) {
                Spacer(Modifier.height(10.dp))
                SparklineChart(
                    values = history,
                    lineColor = netColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                )
            }
        }
    }
}

@Composable
private fun RatioRow(label: String, ratio: Double?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextMuted, fontSize = 13.sp)
        val text = if (ratio != null && ratio > 0) {
            val pct = (ratio / (1.0 + ratio)) * 100.0
            String.format(Locale.US, "%.2f (多 %.1f%%)", ratio, pct)
        } else "--"
        Text(
            text = text,
            color = if ((ratio ?: 1.0) >= 1.0) BullGreen else BearRed,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun MetricMini(label: String, value: String, valueColor: Color = TextPrimary) {
    Column {
        Text(label, color = TextMuted, fontSize = 11.sp)
        Text(
            text = value,
            color = valueColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun SparklineChart(values: List<Double>, lineColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - (((v - min) / range).toFloat() * size.height * 0.85f + size.height * 0.08f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = lineColor, style = Stroke(width = 4f))
        drawLine(
            color = DividerDark,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 2f
        )
    }
}

private fun formatPrice(price: Double): String {
    return when {
        price >= 1000 -> DecimalFormat("#,##0.00").format(price)
        price >= 1 -> DecimalFormat("0.000").format(price)
        else -> DecimalFormat("0.000000").format(price)
    }
}

private fun formatQty(qty: Double): String {
    return DecimalFormat("#,##0.##").format(qty)
}

private fun formatCompactUsd(amount: Double): String {
    val abs = kotlin.math.abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        abs >= 1_000_000_000 -> String.format(Locale.US, "%s$%.2fB", sign, abs / 1_000_000_000)
        abs >= 1_000_000 -> String.format(Locale.US, "%s$%.2fM", sign, abs / 1_000_000)
        abs >= 1_000 -> String.format(Locale.US, "%s$%.1fK", sign, abs / 1_000)
        else -> String.format(Locale.US, "%s$%.0f", sign, abs)
    }
}

private fun formatSignedUsd(amount: Double): String {
    val prefix = if (amount >= 0) "+" else ""
    return prefix + formatCompactUsd(amount)
}
