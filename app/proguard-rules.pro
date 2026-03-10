# Keep data classes
-keepclassmembers class com.pdfreader.app.data.model.** { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
