# R8 / ProGuard 规则
#
# 这里只放「不写就一定会坏」的规则，不做无差别 keep。
# 全量 keep 会让 R8 失去意义：代码不会消失，包体积也不会变小。

# ---------------------------------------------------------------- 内置离线 TTS

# sherpa-onnx 与 ONNX Runtime 都是 JNI 库：Java 这一侧的类名、方法名、
# 字段名由 C++ 侧按字符串硬编码查找，R8 一旦改名或裁剪，
# 表现就是加载 .so 时 UnsatisfiedLinkError / NoSuchMethodError。
#
# 只 keep 这两个包的 public API 表面，不 keep 其余实现细节。
-keep class com.k2fsa.sherpa.onnx.** { public *; }
-keep class com.microsoft.onnxruntime.** { public *; }
-keepclassmembers class com.k2fsa.sherpa.onnx.** {
    native <methods>;
    long fGetTensorDataBufferAddress(java.nio.ByteBuffer);
}
-keepclasseswithmembernames class com.k2fsa.sherpa.onnx.** {
    native <methods>;
}

# sherpa-onnx 内部通过反射读取配置对象上的字段名，改名同样会炸。
-keepclassmembers class com.k2fsa.sherpa.onnx.** {
    <fields>;
}

# ONNX Runtime 会按类名去 so 里找对应实现（C++ 侧的 ORT_CLASS 宏），
# 所以连私有实现类也不能动。
-keep class com.microsoft.onnxruntime.** { *; }

# JNI 抛出的异常栈里会带类名，混淆后崩溃报告对用户毫无意义。
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
