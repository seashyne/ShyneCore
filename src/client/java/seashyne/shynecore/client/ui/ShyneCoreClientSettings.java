package seashyne.shynecore.client.ui;

public final class ShyneCoreClientSettings {
    private static ShyneClientConfig INSTANCE;
    private ShyneCoreClientSettings() {}
    public static void init() { INSTANCE = ShyneClientConfig.load(); }
    public static ShyneClientConfig get() { if (INSTANCE == null) init(); return INSTANCE; }
    public static void save() { if (INSTANCE != null) INSTANCE.save(); }
}
