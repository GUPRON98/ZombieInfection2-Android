package javax.microedition.lcdui;

import android.content.Context;
import android.util.Log;
import java.io.InputStream;
import java.io.IOException;
import java.io.File;
import java.io.FileInputStream;

public class ResourceLoader {
    private static final String TAG = "ResourceLoader";
    public static Context appContext;

    public static InputStream open(Class<?> caller, String path) {
        return open(path);
    }

    public static InputStream open(String path) {
        if (path == null) return null;
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        InputStream is = null;
        if (appContext != null) {
            try {
                is = appContext.getAssets().open(path);
            } catch (IOException ignored) {}
        }
        if (is == null) {
            try {
                is = ResourceLoader.class.getClassLoader().getResourceAsStream("assets/" + path);
            } catch (Throwable ignored) {}
        }
        if (is == null) {
            try {
                is = ResourceLoader.class.getClassLoader().getResourceAsStream(path);
            } catch (Throwable ignored) {}
        }
        if (is == null) {
            try {
                is = ResourceLoader.class.getResourceAsStream("/" + path);
            } catch (Throwable ignored) {}
        }
        Log.i(TAG, "open('" + path + "') -> " + (is != null ? "SUCCESS" : "NOT FOUND"));
        return is;
    }
}
