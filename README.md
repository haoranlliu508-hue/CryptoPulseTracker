# CryptoPulseTracker (Android Kotlin + Jetpack Compose)

实时加密货币行情、爆仓数据、多空人数比与合约/现货资金流向追踪 App 源码工程。

## 核心功能
1. **多交易所实时行情对比**:
   - OKX: `GET https://www.okx.com/api/v5/market/ticker?instId={SYMBOL}-USDT`
   - Coinbase: `GET https://api.exchange.coinbase.com/products/{SYMBOL}-USD/ticker`
   - Gate.io: `GET https://api.gateio.ws/api/v4/spot/tickers?currency_pair={SYMBOL}_USDT`
   - 支持跨所价差计算与自动轮询（3s / 5s / 10s / 暂停）。
2. **爆仓数据与爆仓价格**:
   - OKX 公共强平单 (`GET /api/v5/public/liquidation-orders`)
   - Gate.io 合约爆仓单 (`GET /api/v4/futures/usdt/liq_orders`) 与 24h 多空爆仓统计
3. **多空人数比**:
   - OKX 全账户多空人数比、精英交易员多空比 (`GET /api/v5/rubik/stat/contracts/long-short-account-ratio-contract*`)
   - Gate.io 账户多空比、主动买卖多空比与大户多空比 (`GET /api/v4/futures/usdt/contract_stats`)
4. **合约与现货资金流向**:
   - OKX 现货 (`instType=SPOT`) 与合约 (`instType=CONTRACTS`) 主动买入/卖出成交量及净流入 (`GET /api/v5/rubik/stat/taker-volume`)
   - Gate.io 合约未平仓总价值 (Open Interest USD)

## 编译生成 APK
1. 使用 **Android Studio (Koala / Ladybug 或更高版本)** 打开 `CryptoPulseTracker` 目录。
2. 等待 Gradle Sync 完成（需联网下载 Maven 依赖）。
3. 点击 `Build -> Build Bundle(s) / APK(s) -> Build APK(s)`，或在终端执行：
   ```bash
   ./gradlew assembleDebug
   ```
   生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。
