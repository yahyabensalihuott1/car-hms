package seg3x02.carhms

import io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME
import io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME
import org.junit.platform.suite.api.ConfigurationParameter
import org.junit.platform.suite.api.IncludeEngines
import org.junit.platform.suite.api.SelectClasspathResource
import org.junit.platform.suite.api.Suite

/** Exécute tous les contrats Cucumber avec ./gradlew test. */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("seg3x02/carhms/contracts")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "seg3x02.carhms.steps")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty, summary, html:build/reports/cucumber.html")
class RunCucumberTest
