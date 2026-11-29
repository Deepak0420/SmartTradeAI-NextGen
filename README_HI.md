# SmartTradeAI NextGen — Foundation v0.1.0

यह नया Android Studio प्रोजेक्ट है। पुराने SmartTradeAI source code पर निर्भर नहीं है।

## अभी क्या शामिल है
- Kotlin + Jetpack Compose Android app
- BTCUSDT Spot public WebSocket feed
- BTCUSDT USDⓈ-M Futures public market feed
- 1m / 5m / 15m / 1h kline subscriptions
- Futures aggregate trades, mark price और force-order event display
- स्पष्ट Read-only UI; कोई API key, account permission या order-placement code नहीं
- Connection status और basic parse-failure tolerance

## अभी क्या शामिल नहीं है
- छह AI engines
- Order book depth snapshot + diff synchronization
- Open Interest / Funding REST polling
- Liquidation heatmap (public force-order stream complete market history नहीं है)
- Account balance / positions
- Floating overlay / foreground service
- Backtesting और signal generation

इनको चरणबद्ध तरीके से जोड़ा जाएगा। इस Foundation को अभी production-ready या verified live APK न मानें।

## खोलने का तरीका
1. ZIP extract करें।
2. Android Studio में `SmartTradeAI-NextGen` folder खोलें।
3. Gradle Sync पूरा होने दें।
4. JDK 17 चुनें।
5. Android SDK Platform 35 install हो।
6. फोन में USB debugging चालू करके Run करें।

यदि Android Studio Gradle wrapper माँगे, तो Android Studio के Gradle setup से project sync करें या local Gradle 8.9 चुनें (AGP 8.7.x के लिए compatible).

## Package
`com.smarttradeai.nextgen`

## Binance stream references
- Spot streams: https://developers.binance.com/docs/binance-spot-api-docs/web-socket-streams
- USDⓈ-M Futures market streams: https://developers.binance.com/en/docs/products/derivatives-trading-usds-futures/websocket-market-streams
- Binance docs catalog: https://developers.binance.com/en/docs/catalog

**Endpoint note:** Binance ने USDⓈ-M Futures WebSocket routes में `/market`, `/public`, `/private` paths जोड़े/बदले हैं। इस starter में `/market` route रखा गया है; exact stream routing को current Binance docs और runtime connection test से verify करना आवश्यक है। यदि Futures feed `ERROR` दिखाए तो screenshot/logcat भेजें; endpoint path को official docs के अनुसार ठीक करेंगे। Spot और Futures दोनों अलग connections हैं।

## Safety
- कोई trade endpoint नहीं।
- कोई API secret नहीं।
- कोई auto trading नहीं।
- Market data को stale होने पर Live नहीं दिखाना चाहिए; अगली iteration में freshness watchdog जोड़ा जाएगा।


## Mobile-only build using GitHub Actions
This project includes `.github/workflows/android.yml`.
1. Upload/extract the project files into the root of a GitHub repository (the `.github` folder must also be uploaded).
2. Open the repository in a browser and select **Actions**.
3. Select **Build SmartTradeAI Android APK**.
4. Press **Run workflow** (or push a commit to main/master).
5. When the run completes successfully, open the run and download the artifact named `SmartTradeAI-NextGen-debug-apk`.
6. Extract the artifact ZIP and install `app-debug.apk` on your Android phone. Allow installation from that source only if you trust the repository and build.

GitHub Actions builds the APK in the cloud; Android Studio is not required on your phone. The build result must show a green successful run before treating the APK as built.
