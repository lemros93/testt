package sk.automation.utils;

public class StepContext {
    private static final ThreadLocal<String> resolvedStepName = new ThreadLocal<>();
    private static final ThreadLocal<String> currentStepName = new ThreadLocal<>();
    private static final ThreadLocal<String> lastScreenshotPath = new ThreadLocal<>();

    public static void setLastScreenshotPath(String path) { lastScreenshotPath.set(path); }
    public static String getLastScreenshotPath() { return lastScreenshotPath.get(); }

    public static void setCurrentStepName(String name) { currentStepName.set(name); }
    public static String getCurrentStepName() { return currentStepName.get() != null ? currentStepName.get() : "step"; }

    public static void setResolvedName(String name) { resolvedStepName.set(name); }
    public static String getResolvedName() { return resolvedStepName.get(); }

    public static void clear() {
        resolvedStepName.remove();
        currentStepName.remove();
        lastScreenshotPath.remove();
    }
}