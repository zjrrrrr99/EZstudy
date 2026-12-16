# Room / Compose 的 consumer rules 已经够用，这里只补 ML Kit 和反射相关的保险
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# 备份/恢复用 org.json 手工解析，不涉及反射，无需 keep
