package com.gameloft.zombieinfection2;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import java.io.File;
import java.lang.reflect.Method;
import javax.microedition.lcdui.ResourceLoader;
import javax.microedition.midlet.MIDlet;

public final class MainActivity extends Activity {
    private static final String TAG = "ZombieInfection2";
    private static final String PREFS = "ZI2_PREFS";
    private static final float BASE_W = 800f;
    private static final float BASE_H = 480f;

    private int orientationMode = 0; // 0 = Landscape, 1 = Portrait, 2 = Auto
    private int displayMode = 1;     // 1 = Fullscreen Stretch, 0 = Fit 800x480

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        orientationMode = sp.getInt("orientation_mode", 0);
        displayMode = sp.getInt("display_mode", 1);
        applyOrientation(orientationMode);

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getWindow().getAttributes().layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        hideSystemBars();

        ResourceLoader.appContext = getApplicationContext();
        System.setProperty("microedition.locale", "en");
        System.setProperty("microedition.platform", "SamsungS8000");
        MIDlet.onDestroyCallback = () -> runOnUiThread(this::finish);

        cleanupCorruptRms();

        GameView gameView = new GameView();
        setContentView(gameView);

        new Thread(() -> {
            try {
                Thread.sleep(120);
                Class<?> midletClass = Class.forName("GloftZOM2");
                MIDlet midlet = (MIDlet) midletClass.getDeclaredConstructor().newInstance();
                Method startApp = midletClass.getMethod("startApp");
                startApp.setAccessible(true);
                startApp.invoke(midlet);
                Log.i(TAG, "GloftZOM2 MIDlet started");
            } catch (Throwable t) {
                Log.e(TAG, "Could not start GloftZOM2", t);
                runOnUiThread(() -> {
                    if (!isFinishing()) {
                        new AlertDialog.Builder(this)
                                .setMessage("Zombie Infection 2 gagal dimulai.")
                                .setPositiveButton(android.R.string.ok, (d, w) -> finish())
                                .show();
                    }
                });
            }
        }, "ZI2-Startup").start();
    }

    private void cleanupCorruptRms() {
        try {
            File rmsDir = new File(getFilesDir(), "rms");
            File[] stores = rmsDir.listFiles();
            if (stores == null) return;
            for (File store : stores) {
                File rec1 = new File(store, "1.rec");
                if (rec1.exists() && rec1.length() == 0) {
                    rec1.delete();
                }
            }
        } catch (Throwable ignored) {}
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
    }

    private void applyOrientation(int mode) {
        orientationMode = mode;
        if (mode == 0) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        } else if (mode == 1) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_USER);
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putInt("orientation_mode", orientationMode).apply();
    }

    private void showOptionsDialog(GameView view) {
        String dispLabel = displayMode == 1 ? "Layar: Fullscreen Stretch" : "Layar: Fit 800x480";
        String orientLabel = orientationMode == 0 ? "Orientasi: Landscape"
                : (orientationMode == 1 ? "Orientasi: Portrait" : "Orientasi: Auto");
        String fpsLabel = "Kecepatan: " + javax.microedition.lcdui.Canvas.getFpsDescription();
        String godLabel = "Cheat God Mode: " + (javax.microedition.lcdui.Canvas.cheatGodMode ? "ON" : "OFF");
        String ammoLabel = "Cheat Unlimited Ammo: " + (javax.microedition.lcdui.Canvas.cheatUnlimitedAmmo ? "ON" : "OFF");
        String ohkLabel = "Cheat One Hit Kill: " + (javax.microedition.lcdui.Canvas.cheatOneHitKill ? "ON" : "OFF");
        AlertDialog.Builder b = new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK);
        b.setTitle("Opsi Zombie Infection 2");
        b.setItems(new String[]{dispLabel, orientLabel, fpsLabel, godLabel, ammoLabel, ohkLabel, "Restart Game"}, (d, which) -> {
            if (which == 0) {
                displayMode = displayMode == 1 ? 0 : 1;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putInt("display_mode", displayMode).apply();
                view.updateLayout(view.getWidth(), view.getHeight());
            } else if (which == 1) {
                applyOrientation((orientationMode + 1) % 3);
            } else if (which == 2) {
                javax.microedition.lcdui.Canvas.cycleFps();
            } else if (which == 3) {
                javax.microedition.lcdui.Canvas.toggleGodMode();
            } else if (which == 4) {
                javax.microedition.lcdui.Canvas.toggleUnlimitedAmmo();
            } else if (which == 5) {
                javax.microedition.lcdui.Canvas.toggleOneHitKill();
            } else if (which == 6) {
                recreate();
            }
        });
        b.setNegativeButton("Tutup", null);
        AlertDialog dlg = b.create();
        dlg.setOnDismissListener(c -> hideSystemBars());
        dlg.show();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK: key = -7; break;
            case KeyEvent.KEYCODE_MENU: key = -6; break;
            case KeyEvent.KEYCODE_DPAD_UP: key = -1; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: key = -2; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: key = -3; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: key = -4; break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: key = -5; break;
            default: return super.dispatchKeyEvent(event);
        }
        javax.microedition.lcdui.Canvas c = javax.microedition.lcdui.Canvas.currentInstance;
        if (c == null) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN) c.keyPressed(key);
        if (event.getAction() == KeyEvent.ACTION_UP) c.keyReleased(key);
        return true;
    }

    private final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
        private volatile boolean running;
        private Thread renderThread;
        private final Matrix drawMatrix = new Matrix();
        private final RectF rectGame = new RectF();
        private final RectF rectOpsi = new RectF();
        private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint opsiBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint opsiRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint opsiTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        GameView() {
            super(MainActivity.this);
            getHolder().addCallback(this);
            opsiBgPaint.setColor(0x66111827);
            opsiRimPaint.setStyle(Paint.Style.STROKE);
            opsiRimPaint.setColor(0x889CA3AF);
            opsiTextPaint.setColor(0xDDFFFFFF);
            opsiTextPaint.setTextAlign(Paint.Align.CENTER);
            opsiTextPaint.setFakeBoldText(true);
        }

        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            running = true;
            renderThread = new Thread(this, "ZI2-Render");
            renderThread.start();
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            updateLayout(width, height);
        }

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            running = false;
            if (renderThread != null) {
                try {
                    renderThread.join(500);
                } catch (InterruptedException ignored) {}
                renderThread = null;
            }
        }

        void updateLayout(int w, int h) {
            if (w <= 0 || h <= 0) return;
            // Rotate 480x800 Samsung S8000 framebuffer by -90 degrees to 800x480 landscape
            drawMatrix.setRotate(-90f);
            drawMatrix.postTranslate(0f, BASE_H);
            if (displayMode == 1) {
                drawMatrix.postScale(w / BASE_W, h / BASE_H);
                rectGame.set(0f, 0f, w, h);
            } else {
                float scale = Math.min(w / BASE_W, h / BASE_H);
                float dw = BASE_W * scale;
                float dh = BASE_H * scale;
                float dx = (w - dw) / 2f;
                float dy = (h - dh) / 2f;
                drawMatrix.postScale(scale, scale);
                drawMatrix.postTranslate(dx, dy);
                rectGame.set(dx, dy, dx + dw, dy + dh);
            }
            float d = getResources().getDisplayMetrics().density;
            float bw = 64f * d;
            float bh = 26f * d;
            float top = 8f * d;
            rectOpsi.set((w - bw) / 2f, top, (w + bw) / 2f, top + bh);
            opsiRimPaint.setStrokeWidth(1.2f * d);
            opsiTextPaint.setTextSize(12f * d);
        }

        @Override
        public void run() {
            while (running) {
                Canvas canvas = null;
                try {
                    canvas = getHolder().lockCanvas();
                    if (canvas != null) {
                        canvas.drawColor(Color.BLACK);
                        synchronized (javax.microedition.lcdui.Canvas.swapLock) {
                            Bitmap bmp = javax.microedition.lcdui.Canvas.displayBitmap;
                            if (bmp != null) {
                                canvas.drawBitmap(bmp, drawMatrix, bitmapPaint);
                            }
                        }
                        if (!rectOpsi.isEmpty()) {
                            float r = rectOpsi.height() * 0.45f;
                            canvas.drawRoundRect(rectOpsi, r, r, opsiBgPaint);
                            canvas.drawRoundRect(rectOpsi, r, r, opsiRimPaint);
                            Paint.FontMetrics fm = opsiTextPaint.getFontMetrics();
                            float ty = rectOpsi.centerY() - (fm.ascent + fm.descent) / 2f;
                            canvas.drawText("OPSI", rectOpsi.centerX(), ty, opsiTextPaint);
                        }
                    }
                } finally {
                    if (canvas != null) {
                        getHolder().unlockCanvasAndPost(canvas);
                    }
                }
                try {
                    Thread.sleep(16);
                } catch (InterruptedException ignored) {}
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            float tx = event.getX();
            float ty = event.getY();

            if ((action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN)
                    && !rectOpsi.isEmpty()
                    && tx >= rectOpsi.left - 8f && tx <= rectOpsi.right + 8f
                    && ty >= rectOpsi.top - 8f && ty <= rectOpsi.bottom + 8f) {
                showOptionsDialog(this);
                return true;
            }

            javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
            if (game == null || rectGame.width() <= 0 || rectGame.height() <= 0) return true;

            float nx = (tx - rectGame.left) / rectGame.width();
            float ny = (ty - rectGame.top) / rectGame.height();
            int gx = Math.round((1f - ny) * 480f);
            int gy = Math.round(nx * 800f);
            if (gx < 0) gx = 0;
            if (gx > 479) gx = 479;
            if (gy < 0) gy = 0;
            if (gy > 799) gy = 799;

            switch (action) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN:
                    game.pointerPressed(gx, gy);
                    break;
                case MotionEvent.ACTION_MOVE:
                    game.pointerDragged(gx, gy);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_CANCEL:
                    game.pointerReleased(gx, gy);
                    break;
            }
            return true;
        }
    }
}
