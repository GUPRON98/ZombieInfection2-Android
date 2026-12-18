package javax.microedition.midlet;

import java.util.HashMap;

public abstract class MIDlet {
    public static MIDlet instance;
    public static Runnable onDestroyCallback;
    public static HashMap<String, String> appProperties = new HashMap<>();

    static {
        appProperties.put("MIDlet-1", "Zombie Infection 2, /icon.png, GloftZOM2");
        appProperties.put("MIDlet-Icon", "/icon.png");
        appProperties.put("MIDlet-Name", "Zombie Infection 2");
        appProperties.put("MIDlet-Vendor", "[ANDREW-LVIV] / Gameloft SA");
        appProperties.put("MIDlet-Version", "1.2.2");
        appProperties.put("MIDlet-Description", "The root of fear lies in the Brazilian jungle.");
        appProperties.put("MIDlet-Info-URL", "http://andrew-lviv.net");
        appProperties.put("MIDlet-Touch-Support", "TRUE");
        appProperties.put("MIDlet-Data-Size", "8192");
        appProperties.put("Manifest-Version", "1.0");
        appProperties.put("MicroEdition-Configuration", "CLDC-1.1");
        appProperties.put("MicroEdition-Profile", "MIDP-2.0");
        appProperties.put("microedition.locale", "en");
    }

    public MIDlet() {
        instance = this;
    }

    protected abstract void startApp() throws MIDletStateChangeException;
    protected abstract void pauseApp();
    protected abstract void destroyApp(boolean unconditional) throws MIDletStateChangeException;

    public void notifyDestroyed() {
        if (onDestroyCallback != null) {
            onDestroyCallback.run();
        }
    }
    public void notifyPaused() {}

    public boolean platformRequest(String url) {
        return false;
    }

    public String getAppProperty(String key) {
        return appProperties.get(key);
    }
}
