# Add project specific ProGuard / R8 rules here.

# Preserve line numbers for Play Console crash reports while hiding source file names
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Required attributes for Kotlinx Serialization & Navigation Compose type-safe routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Keep Companion and generated $serializer on all @Serializable classes
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class salestaxcalculator.example.bcsalestax.**$$serializer { *; }
-keepclassmembers class salestaxcalculator.example.bcsalestax.** {
    *** Companion;
}
-keepclasseswithmembers class salestaxcalculator.example.bcsalestax.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep type-safe Navigation Compose route objects/classes
-keep @kotlinx.serialization.Serializable class salestaxcalculator.example.bcsalestax.ui.navigation.** { *; }

# Keep Glance AppWidget receiver & widget entrypoints
-keep class salestaxcalculator.example.bcsalestax.widget.** { *; }