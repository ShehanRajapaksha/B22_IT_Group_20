package com.sparkz.qa_automation.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * Runs Member 05 REST Assured/Cucumber Client registration API scenarios.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m5/m5_api.feature")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.sparkz.qa_automation")
public class M5ApiTest {
}
