package sk.automation.reporter;

import com.google.gson.Gson;
import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.*;
import sk.automation.utils.RunContext;
import sk.automation.utils.StepContext;

import java.io.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class KibanaReporter implements ConcurrentEventListener {

    private static final Gson gson = new Gson();
    private static final String TEMP_JSON = "target/kibana_temp.json";
    private static final String FINAL_CSV = "target/kibana_report.csv";

    // Pomocné mapy pre unikátne ID v rámci jedného behu
    private static final Map<String, String> featureUids = new ConcurrentHashMap<>();
    private final Map<UUID, ScenarioContext> scenarioCache = new ConcurrentHashMap<>();

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestCaseStarted.class, this::handleTestCaseStarted);
        publisher.registerHandlerFor(TestStepFinished.class, this::handleTestStepFinished);
        publisher.registerHandlerFor(TestCaseFinished.class, this::handleTestCaseFinished);
        publisher.registerHandlerFor(TestRunFinished.class, this::handleRunFinished);
        publisher.registerHandlerFor(TestStepStarted.class, this::handleStepStarted);
    }

    private void handleTestCaseStarted(TestCaseStarted event) {
        String featureUri = event.getTestCase().getUri().toString();
        String fUid = featureUids.computeIfAbsent(featureUri, k -> UUID.randomUUID().toString());

        ScenarioContext ctx = new ScenarioContext();
        ctx.scenarioUniqueUid = UUID.randomUUID().toString();
        ctx.featureUniqueUid = fUid;
        ctx.startTimestamp = Instant.now().toString();
        scenarioCache.put(event.getTestCase().getId(), ctx);
    }

    private void handleStepStarted(TestStepStarted event) {
        if (event.getTestStep() instanceof PickleStepTestStep) {
            PickleStepTestStep step = (PickleStepTestStep) event.getTestStep();
            StepContext.setCurrentStepName(step.getStep().getText());
        }
    }

    private void handleTestStepFinished(TestStepFinished event) {
        ScenarioContext ctx = scenarioCache.get(event.getTestCase().getId());
        if (ctx == null) return;

        if (event.getTestStep() instanceof HookTestStep) {
            HookTestStep hook = (HookTestStep) event.getTestStep();
            if (hook.getHookType() == HookType.BEFORE) {
                ctx.beforeDuration += event.getResult().getDuration().toMillis();
                ctx.beforeStatus = event.getResult().getStatus().toString();
                ctx.beforeMatch = hook.getCodeLocation();
            } else if (hook.getHookType() == HookType.AFTER) {
                ctx.afterDuration += event.getResult().getDuration().toMillis();
                ctx.afterStatus = event.getResult().getStatus().toString();
                ctx.afterMatch = hook.getCodeLocation();
            }
        } else if (event.getTestStep() instanceof PickleStepTestStep) {
            PickleStepTestStep step = (PickleStepTestStep) event.getTestStep();
            StepData sd = new StepData();

            String resolvedName = StepContext.getResolvedName();
            String finalName = (resolvedName != null) ? resolvedName : step.getStep().getText();

            sd.name = step.getStep().getText();
            sd.resolvedName = finalName;
            sd.screenshotPath = StepContext.getLastScreenshotPath();
            sd.keyword = step.getStep().getKeyword();
            sd.line = step.getStep().getLine();
            sd.duration = event.getResult().getDuration().toMillis();
            sd.status = event.getResult().getStatus().toString();
            sd.matchLocation = step.getCodeLocation();
            sd.error = event.getResult().getError() != null ?
                    event.getResult().getError().getMessage().replace(",", ";").replace("\n", " ") : "";
            ctx.steps.add(sd);
        }
    }

    private void handleTestCaseFinished(TestCaseFinished event) {
        ScenarioContext ctx = scenarioCache.remove(event.getTestCase().getId());
        if (ctx == null) return;

        TestCase testCase = event.getTestCase();
        String uriString = testCase.getUri().toString();
        String featureName = uriString.substring(uriString.lastIndexOf("/") + 1).replace(".feature", "");

        synchronized (this) {
            try (PrintWriter out = new PrintWriter(new FileWriter(TEMP_JSON, true))) {
                for (StepData step : ctx.steps) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("Step_start_timestamp", ctx.startTimestamp);
                    row.put("Feature_name", featureName);
                    row.put("Feature_description", ""); // Cucumber 7 nepodporuje ľahký prístup k desc bez gherkin parsera
                    row.put("Feature_uri", testCase.getUri().toString());
                    row.put("Scenario_before_result_duration", ctx.beforeDuration);
                    row.put("Scenario_before_result_status", ctx.beforeStatus);
                    row.put("Scenario_before_match_location", ctx.beforeMatch);
                    row.put("Scenario_line", testCase.getLine());
                    row.put("Scenario_duration", event.getResult().getDuration().toMillis());
                    row.put("Scenario_name", testCase.getName());
                    row.put("Scenario_description", "");
                    row.put("Scenario_id", testCase.getId());
                    row.put("Scenario_after_result_duration", ctx.afterDuration);
                    row.put("Scenario_after_result_status", ctx.afterStatus);
                    row.put("Scenario_after_match_location", ctx.afterMatch);
                    row.put("Scenario_type", "scenario");
                    row.put("Scenario_keyword", testCase.getKeyword());
                    row.put("Step_duration", step.duration);
                    row.put("Step_status", step.status);
                    row.put("Step_error_message", step.error);
                    row.put("Step_line", step.line);
                    row.put("Step_name", step.name);
                    row.put("Step_resolved_value", step.resolvedName);
                    row.put("Step_match_location", step.matchLocation);

                    row.put("Step_screenshot", step.screenshotPath != null ? step.screenshotPath : "");

                    row.put("Step_keyword", step.keyword);
                    row.put("Scenario_uid", testCase.getId());
                    row.put("Feature_uid", ctx.featureUniqueUid);
                    row.put("Scenario_status", event.getResult().getStatus().toString());
                    row.put("Feature_status", event.getResult().getStatus().toString()); // Zjednodušené
                    row.put("Scenario_start_timestamp", ctx.startTimestamp);
                    row.put("Scenario_unique_uid", ctx.scenarioUniqueUid);
                    row.put("Feature_unique_uid", ctx.featureUniqueUid);

                    out.println(gson.toJson(row));
                }
                StepContext.clear();
            } catch (IOException e) { e.printStackTrace(); }
        }
    }

    private void handleRunFinished(TestRunFinished event) {
        File tempFile = new File(TEMP_JSON);
        if (!tempFile.exists()) {
            System.out.println("KibanaReporter: Temporary JSON file not found. No report generated.");
            return;
        }

        // Konverzia do CSV s dynamickými hlavičkami (rovnako ako predtým)
        try (BufferedReader reader = new BufferedReader(new FileReader(tempFile));
             PrintWriter writer = new PrintWriter(new FileWriter(FINAL_CSV))) {

            String line = reader.readLine();
            if (line == null) return;

            Map<String, Object> firstMap = gson.fromJson(line, LinkedHashMap.class);
            List<String> headers = new ArrayList<>(firstMap.keySet());
            writer.println(String.join(",", headers));

            do {
                Map<String, Object> map = gson.fromJson(line, LinkedHashMap.class);
                List<String> values = new ArrayList<>();
                for (String header : headers) {
                    Object val = map.get(header);
                    values.add(val != null ? val.toString() : "");
                }
                writer.println(String.join(",", values));
            } while ((line = reader.readLine()) != null);

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            tempFile.delete();
        }
    }

    // Pomocné triedy pre dáta
    private static class ScenarioContext {
        String startTimestamp, scenarioUniqueUid, featureUniqueUid, beforeStatus = "UNKNOWN", beforeMatch = "", afterStatus = "UNKNOWN", afterMatch = "";
        long beforeDuration = 0, afterDuration = 0;
        List<StepData> steps = new ArrayList<>();
    }

    private static class StepData {
        String name, keyword, status, error, matchLocation, resolvedName, screenshotPath;
        int line;
        long duration;
    }
}