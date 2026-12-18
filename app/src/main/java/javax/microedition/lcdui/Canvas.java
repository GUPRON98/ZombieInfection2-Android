package javax.microedition.lcdui;

import android.graphics.Bitmap;

public abstract class Canvas extends Displayable {
    public static final int UP = 1;
    public static final int DOWN = 6;
    public static final int LEFT = 2;
    public static final int RIGHT = 5;
    public static final int FIRE = 8;
    public static final int GAME_A = 9;
    public static final int GAME_B = 10;
    public static final int GAME_C = 11;
    public static final int GAME_D = 12;

    public static final int KEY_NUM0 = 48;
    public static final int KEY_NUM1 = 49;
    public static final int KEY_NUM2 = 50;
    public static final int KEY_NUM3 = 51;
    public static final int KEY_NUM4 = 52;
    public static final int KEY_NUM5 = 53;
    public static final int KEY_NUM6 = 54;
    public static final int KEY_NUM7 = 55;
    public static final int KEY_NUM8 = 56;
    public static final int KEY_NUM9 = 57;
    public static final int KEY_STAR = 42;
    public static final int KEY_POUND = 35;

    public static volatile Canvas currentInstance;
    public static volatile Bitmap frontBitmap;
    public static volatile Bitmap backBitmap;
    public static volatile Bitmap displayBitmap;
    public static final Object swapLock = new Object();
    public static Graphics displayGraphics;
    public static volatile long frameCounter = 0;

    // Configurable FPS Lock (12 = Nyaman & Pas, 10 = Santai, 15 = Asli J2ME, 18 = Gesit)
    public static volatile int targetFps = 12;
    public static volatile int targetFpsDelay = 83; // 83ms = 12 FPS

    // Cheat Flags
    public static volatile boolean cheatGodMode = false;
    public static volatile boolean cheatUnlimitedAmmo = false;
    public static volatile boolean cheatOneHitKill = false;

    public static boolean toggleGodMode() {
        cheatGodMode = !cheatGodMode;
        return cheatGodMode;
    }

    public static boolean toggleUnlimitedAmmo() {
        cheatUnlimitedAmmo = !cheatUnlimitedAmmo;
        return cheatUnlimitedAmmo;
    }

    public static boolean toggleOneHitKill() {
        cheatOneHitKill = !cheatOneHitKill;
        return cheatOneHitKill;
    }

    public static int filterAmmoCost(int cost) {
        return cheatUnlimitedAmmo ? 0 : cost;
    }

    public static int filterEnemyDamage(int damage) {
        return cheatOneHitKill ? 30000 : damage;
    }

    static {
        // Native Samsung S8000 WVGA Touch Engine: 480x800 (rotated internally by game) Double Buffered
        frontBitmap = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888);
        backBitmap = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888);
        displayBitmap = frontBitmap;
        displayGraphics = new Graphics(backBitmap);
    }

    public static void setTargetFps(int fps) {
        if (fps < 8) fps = 8;
        if (fps > 25) fps = 25;
        targetFps = fps;
        targetFpsDelay = 1000 / fps;
        android.util.Log.i("ZI2_FPS", "Locked FPS to: " + fps + " (" + targetFpsDelay + "ms)");
    }

    public static int cycleFps() {
        int next;
        if (targetFps == 10) {
            next = 12;
        } else if (targetFps == 12) {
            next = 15;
        } else if (targetFps == 15) {
            next = 18;
        } else {
            next = 10;
        }
        setTargetFps(next);
        return next;
    }

    public static String getFpsDescription() {
        switch (targetFps) {
            case 10: return "10 FPS (Santai / Slow Motion)";
            case 12: return "12 FPS (Sangat Nyaman / Pas)";
            case 15: return "15 FPS (Asli J2ME)";
            case 18: return "18 FPS (Sedikit Gesit)";
            default: return targetFps + " FPS";
        }
    }

    private static long lastFpsLogTime = 0;
    private static int framesThisSecond = 0;
    public static volatile int actualFps = 15;

    public static void throttleFrame(long elapsedFrameMs) {
        long targetDelay = targetFpsDelay;
        long sleepTime = targetDelay - elapsedFrameMs;
        if (sleepTime > 0) {
            try {
                Thread.sleep(sleepTime);
            } catch (InterruptedException ignored) {}
        }

        framesThisSecond++;
        long now = System.currentTimeMillis();
        if (now - lastFpsLogTime >= 1000) {
            actualFps = framesThisSecond;
            framesThisSecond = 0;
            lastFpsLogTime = now;
            android.util.Log.i("WZ_FPS", "Target: " + targetFps + " FPS | Actual: " + actualFps + " FPS (sleep: " + sleepTime + "ms, frame: " + elapsedFrameMs + "ms)");
        }
    }

    public Canvas() {
        currentInstance = this;
    }

    public int getWidth() {
        return 480;
    }

    public int getHeight() {
        return 800;
    }

    public boolean hasPointerEvents() {
        return true;
    }

    public boolean hasPointerMotionEvents() {
        return true;
    }

    public void setFullScreenMode(boolean mode) {}

    public void repaint() {
        // Do not invoke serviceRepaints here because i.smali:run() calls both
        // repaint() and serviceRepaints() consecutively. Calling paint() twice
        // per frame caused the game physics and animations to advance at 2x double speed.
    }

    public void repaint(int x, int y, int width, int height) {
        // Do not invoke serviceRepaints here
    }

    public void serviceRepaints() {
        long frameStart = System.currentTimeMillis();
        if (backBitmap != null && displayGraphics != null) {
            displayGraphics.reset(getWidth(), getHeight());
            try {
                paint(displayGraphics);
            } catch (Throwable t) {
                t.printStackTrace();
            }

            // Zero-contention microsecond buffer swap
            synchronized (swapLock) {
                Bitmap temp = frontBitmap;
                frontBitmap = backBitmap;
                backBitmap = temp;
                displayBitmap = frontBitmap;
                displayGraphics.setBitmap(backBitmap);
                frameCounter++;
            }
        }
        long frameElapsed = System.currentTimeMillis() - frameStart;
        throttleFrame(frameElapsed);
    }

    public abstract void paint(Graphics g);

    public void keyPressed(int keyCode) {}
    public void keyReleased(int keyCode) {}
    public void keyRepeated(int keyCode) {}

    public void pointerPressed(int x, int y) {}
    public void pointerReleased(int x, int y) {}
    public void pointerDragged(int x, int y) {}

    public int getGameAction(int keyCode) {
        switch (keyCode) {
            case 50: return UP;
            case 56: return DOWN;
            case 52: return LEFT;
            case 54: return RIGHT;
            case 53: return FIRE;
            default: return 0;
        }
    }

    public int getKeyCode(int gameAction) {
        switch (gameAction) {
            case UP: return 50;
            case DOWN: return 56;
            case LEFT: return 52;
            case RIGHT: return 54;
            case FIRE: return 53;
            default: return 0;
        }
    }

    public String getKeyName(int keyCode) {
        return String.valueOf(keyCode);
    }
}
