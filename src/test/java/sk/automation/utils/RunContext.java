package sk.automation.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class RunContext {
    // Statická premenná, ktorá sa inicializuje iba raz pri štarte JVM
    public static final String RUN_ID = "RUN_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    public static final String BASE_PATH = "target/reports/" + RUN_ID + "/files/";
}