# kotlinx.serialization models are generated at compile time; no reflection keep rules are needed.
# Keep Firebase Messaging service entry points named in the manifest.
-keep class com.bookclub.app.feature.push.BookclubMessagingService { *; }
