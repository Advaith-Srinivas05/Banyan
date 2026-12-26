# Widget buttons name these classes, and Glance makes them by reflection.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }

# Glance runs on WorkManager 2.7 and Room 2.2, which make these by reflection but whose own rules keep only the names.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
