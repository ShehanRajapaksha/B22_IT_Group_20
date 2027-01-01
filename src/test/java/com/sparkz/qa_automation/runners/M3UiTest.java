package com.sparkz.qa_automation.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * Runs Module 3 Selenium UI Cucumber scenarios (M3_UI_01..16).
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m3/m3_ui.feature")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.sparkz.qa_automation")
public class M3UiTest {
}
