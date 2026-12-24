# KothaKey ProGuard / R8 rules
# Keep IME service entry point referenced by AndroidManifest.xml
-keep class io.github.saidur1004.kothakey.ime.KothaKeyInputMethodService { *; }
