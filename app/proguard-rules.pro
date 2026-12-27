# Sona application rules.
#
# 依赖里没有注解处理 / 反射序列化：JSON 全部用平台 org.json 手工解析，模型类不需要 keep。
# Compose / Media3 / Coil / OkHttp / kotlinx-coroutines 都随 AAR 自带 consumer rules，
# 这里只补两类必须自己写的东西：
#   1. 库代码引用了「设备上不一定存在」的可选实现，缺类只是警告，不该让 release 构建失败；
#   2. 崩溃栈要能读（release 也保留行号，只把源文件名抹平）。

# ---- 1. 可选实现的缺类警告 ----
# OkHttp 的 TLS 平台探测会引用 Conscrypt / BouncyCastle / OpenJSSE 与 JSR-305 注解。
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**

# ---- 2. 可读的崩溃栈 ----
# 类名仍然混淆（体积），但保留行号，线上崩溃能定位到具体行。
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ---- 3. Kotlin 常见反射点 ----
# `when` 枚举映射生成的 $WhenMappings 被 kotlinx 组件按名字访问；
# coroutines 的内部实现依赖 volatile 字段的语义。
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
