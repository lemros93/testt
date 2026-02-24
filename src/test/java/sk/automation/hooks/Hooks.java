package sk.automation.hooks;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.WebDriverRunner;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Scenario;
import org.apache.commons.io.FileUtils;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import sk.automation.utils.RunContext;

import java.io.File;
import io.cucumber.java.Before;
import sk.automation.utils.StepContext;

import com.assertthat.selenium_shutterbug.core.Capture;
import com.assertthat.selenium_shutterbug.core.Shutterbug;

public class Hooks {

    @Before
    public void setup() {
        Configuration.browser = "chrome";
        Configuration.headless = false; // Nastavte na true pre CI/CD
        Configuration.reportsFolder = "target/selenide-reports";
    }

    private static final ThreadLocal<Integer> counter = ThreadLocal.withInitial(() -> 1);

    @Before
    public void resetCounter() {
        counter.set(1);
    }

    @AfterStep
    public void takeScreenshotAfterEachStep(Scenario scenario) {
        if (WebDriverRunner.hasWebDriverStarted()) {
            String uriString = scenario.getUri().toString();
            String featureName = uriString.substring(uriString.lastIndexOf("/") + 1).replace(".feature", "");
            String scenarioName = scenario.getName().replaceAll("[^a-zA-Z0-9.-]", "_");
            String stepCleanName = StepContext.getCurrentStepName().replaceAll("[^a-zA-Z0-9]", "_");
            int stepNum = counter.get();
            
            String fileNameBase = String.format("%02d_%s", stepNum, stepCleanName);
            String relativeFolder = "passed/" + featureName + "/" + scenarioName + "/";
            String fullFolder = RunContext.BASE_PATH + relativeFolder;

            saveScreenshot(fullFolder, fileNameBase);

            // Uložíme RELATÍVNU cestu pre Kibanu (začíname od RUN_ID)
            // Predpokladáme, že screenshot bude mať príponu .png
            String kibanaPath = RunContext.RUN_ID + "/files/" + relativeFolder + fileNameBase + ".png";
            StepContext.setLastScreenshotPath(kibanaPath);

            counter.set(stepNum + 1);
        }
    }

    private void saveScreenshot(String folderPath, String fileNameBase) {
        try {
            File folder = new File(folderPath);
            if (!folder.exists()) folder.mkdirs();

            String screenshotType = System.getProperty("screenshot.type", "normal");

            if ("full".equalsIgnoreCase(screenshotType)) {
                // Shutterbug automaticky scrolluje a spája screenshoty
                Shutterbug.shootPage(WebDriverRunner.getWebDriver(), Capture.FULL, true)
                        .withName(fileNameBase)
                        .save(folderPath);
            } else {
                // Klasický Selenide/Selenium screenshot (viewport)
                File scrFile = ((TakesScreenshot) WebDriverRunner.getWebDriver()).getScreenshotAs(OutputType.FILE);
                FileUtils.copyFile(scrFile, new File(folderPath + fileNameBase + ".png"));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}