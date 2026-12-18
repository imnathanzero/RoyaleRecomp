# Keep JNI bridge class and native methods invoked by libp5rimport.so
-keep class git.imnathanzero.royalerecomp.Importer {
    public static native <methods>;
    native <methods>;
}
-keep class git.imnathanzero.royalerecomp.ControllerMotionBridge { *; }
-keep class git.imnathanzero.royalerecomp.GameBridge {
    public static native <methods>;
    native <methods>;
}

# Keep Android entry points declared in AndroidManifest.xml
-keep public class git.imnathanzero.royalerecomp.Launcher { *; }
-keep public class git.imnathanzero.royalerecomp.GameActivity { *; }
-keep public class git.imnathanzero.royalerecomp.ImportService { *; }
-keep public class git.imnathanzero.royalerecomp.ControlsEditor { *; }
-keep public class git.imnathanzero.royalerecomp.LogProvider { *; }
