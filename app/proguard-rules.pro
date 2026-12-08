# Lumen release shrinking rules.
#
# No keeps are needed for the libraries in use: Room, Compose, AndroidX Lifecycle/Core,
# kotlinx-coroutines and Reorderable ship their own consumer R8 rules, the app has no
# reflection or JSON-to-class mapping, and enums persisted by name (Room converters,
# SharedPreferences) use name()/valueOf(), which R8 preserves.

# Keep file/line info so release crash stack traces stay readable (via the mapping file).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
