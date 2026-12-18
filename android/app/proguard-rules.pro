# ML Kit creates its components by reflection. R8 in AGP 9 drops their constructors
# unless they are named here, and the receipt scanner then crashes in release builds.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
