# Keep Firestore data model classes and annotations intact under R8
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.example.model.** { *; }
