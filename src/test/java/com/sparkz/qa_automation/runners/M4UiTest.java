package com.sparkz.qa_automation.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.FILTER_TAGS_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/**
 * Runs Module 4 Selenium UI and reported-bug regression scenarios.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m4/m4_sales_ui.feature")
@SelectClasspathResource("features/m4/m4_member4_bug_regressions.feature")
@ConfigurationParameter(
        key = GLUE_PROPERTY_NAME,
        value = "com.sparkz.qa_automation.steps.m4,com.sparkz.qa_automation.config,com.sparkz.qa_automation.hooks"
)
@ConfigurationParameter(key = FILTER_TAGS_PROPERTY_NAME, value = "@M4 and @ui")
@ConfigurationParameter(
        key = PLUGIN_PROPERTY_NAME,
        value = "pretty, html:target/cucumber-reports/m4-ui-cucumber.html, io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"
)
public class M4UiTest {
}
