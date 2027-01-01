package com.sparkz.qa_automation.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * Runs Module 6 REST Assured API Cucumber scenarios (M6_API_01..15).
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m6/m6_api.feature")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.sparkz.qa_automation")
public class M6ApiTest {
}

