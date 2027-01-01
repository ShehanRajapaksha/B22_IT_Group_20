package com.sparkz.qa_automation.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * Runs Module 1 REST Assured API Cucumber scenarios (M1_API_01..15).
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m1/m1_api.feature")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.sparkz.qa_automation")
public class M1ApiTest {
}
