# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep useful diagnostics after minification.  Line numbers and source names make
# release stack traces actionable during the initial rollout.
-keepattributes Signature,Exceptions,InnerClasses,EnclosingMethod,*Annotation*,SourceFile,LineNumberTable

# Keep every SPG-owned class/member unchanged.  This covers:
# - Android manifest entry points
# - hard-coded ComponentName targets
# - exported Binder service implementations
# - AIDL-generated Stub/Proxy/Default classes under the SPG package
# - public Bundle-key contract constants used by clients/tests
-keep class com.samsung.android.pccga.** { *; }

# Extra defensive AIDL/Binder coverage in case additional interfaces are added
# outside the package above in the future.
-keep class * implements android.os.IInterface { *; }
-keep class * extends android.os.Binder { *; }

# Keep Android framework entry-point class names and constructors explicit even
# though current SPG classes are already covered by the package keep rules above.
-keep public class * extends android.app.Activity { public <init>(); }
-keep public class * extends android.app.Service { public <init>(); }
-keep public class * extends android.content.BroadcastReceiver { public <init>(); }
-keep public class * extends android.content.ContentProvider { public <init>(); }

# Keep members explicitly exposed to WebView JavaScript if introduced later.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Do not add broad -dontwarn rules here.  Missing-class warnings should be fixed
# with targeted rules only after a release minified build reports a concrete issue.
