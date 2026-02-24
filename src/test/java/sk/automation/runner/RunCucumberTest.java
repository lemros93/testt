package sk.automation.runner;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = "cucumber.glue", value = "sk.automation.steps, sk.automation.hooks")
@ConfigurationParameter(key = "cucumber.plugin", value = "pretty, sk.automation.reporter.KibanaReporter")
@ConfigurationParameter(key = "cucumber.publish.quiet", value = "true")

public class RunCucumberTest {
    // Táto trieda zostáva prázdna.
    // Slúži len ako nosič anotácií pre JUnit Platform.
}