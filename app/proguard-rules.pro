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

# LiteRT-LM (on-device AI scan): its native library looks up Kotlin classes and methods by name, and the AAR ships no
# rules of its own.
-keep class com.google.ai.edge.litertlm.** { *; }

# Netty (web dashboard) creates its channels by reflection, looks up some of its methods by name and reads @Sharable at
# runtime: without the last rule only the first browser connection gets an answer.
-keepnames class io.netty.**
-keepclassmembers class io.netty.** { *; }
-keep,allowshrinking,allowobfuscation @io.netty.channel.ChannelHandler$Sharable class *

# Glance remembers which widget sits on the home screen by its class name, so the name must be the same in every release
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidget
# Glance creates the action of a widget button by reflection. Its own rule keeps the class but, since AGP 9, no longer the
# constructor: without this the button does nothing.
-keepclassmembers class * extends androidx.glance.appwidget.action.ActionCallback { <init>(); }

# Optional or desktop-only classes Netty and Ktor mention, absent on Android
-dontwarn io.netty.internal.tcnative.**
-dontwarn java.lang.management.**
-dontwarn javax.naming.ldap.**
-dontwarn jdk.jfr.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**
