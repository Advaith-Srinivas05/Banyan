# Widget buttons name these classes, and Glance makes them by reflection.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }
