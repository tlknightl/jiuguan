# Keep JavascriptInterface methods for Blob/DataURL download bridge, AccountManager bridge, and ReplyNotify bridge
-keepclassmembers class com.sillytavern.viewer.MainActivity$BlobDownloadBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.sillytavern.viewer.MainActivity$AccountManagerBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.sillytavern.viewer.MainActivity$ReplyNotifyBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
