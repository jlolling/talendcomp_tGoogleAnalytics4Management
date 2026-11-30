package de.jlo.talendcomp.google.analytics.ga4.manage.v1;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Runs real requests against the Google Analytics 4 Admin and Data API.
 * <p>
 * The settings are read from the file <code>ga4_input_test.properties</code> in the user home directory,
 * the same file as used by the tests of tGoogleAnalytics4Input. Only <code>credential.file</code> is needed here.
 * Another file can be set with the system property <code>ga4.test.properties</code>.
 * If the file does not exist, the tests are skipped.
 * See <code>src/test/resources/ga4_input_test.properties.example</code> for the keys.
 */
public class TestGoogleAnalyticsManagement {

	private static final String PROPERTIES_FILE_NAME = "ga4_input_test.properties";
	private static final String PROPERTIES_FILE_SYSTEM_PROPERTY = "ga4.test.properties";

	private GoogleAnalyticsManagement gm;

	private static File getPropertiesFile() {
		String path = System.getProperty(PROPERTIES_FILE_SYSTEM_PROPERTY);
		if (path != null && path.trim().isEmpty() == false) {
			return new File(path.trim());
		}
		return new File(System.getProperty("user.home"), PROPERTIES_FILE_NAME);
	}

	private static String getRequired(Properties props, String key) {
		String value = props.getProperty(key);
		if (value == null || value.trim().isEmpty()) {
			throw new IllegalStateException("Property " + key + " is missing in the test properties file");
		}
		return value.trim();
	}

	@Before
	public void setup() throws Exception {
		File propertiesFile = getPropertiesFile();
		assumeTrue("Test properties file " + propertiesFile.getAbsolutePath() + " not found, skip test", propertiesFile.canRead());
		Properties props = new Properties();
		try (InputStream in = new FileInputStream(propertiesFile)) {
			props.load(in);
		}
		gm = new GoogleAnalyticsManagement();
		gm.setJsonCredentialFile(getRequired(props, "credential.file"));
		gm.initializeAdminClient();
	}

	@After
	public void tearDown() {
		if (gm != null) {
			gm.close();
		}
	}

	@Test
	public void testCollectAccounts() throws Exception {
		gm.collectAccounts();
		int countAccounts = 0;
		while (gm.next() && gm.hasCurrentAccount()) {
			System.out.println("Account: " + gm.getCurrentAccount().getName() + " (" + gm.getCurrentAccount().getDisplayName() + ")");
			countAccounts++;
		}
		assertTrue("No accounts received", countAccounts > 0);
	}

	@Test
	public void testCollectProperties() throws Exception {
		gm.collectAccounts();
		gm.collectProperties();
		int countProperties = 0;
		while (gm.next()) {
			if (gm.hasCurrentProperty()) {
				System.out.println("Property: " + gm.getCurrentProperty().getId() + " (" + gm.getCurrentProperty().getDisplayName() + ")");
				countProperties++;
			}
		}
		assertTrue("No properties received", countProperties > 0);
	}

	@Test
	public void testCollectDimensionsAndMetrics() throws Exception {
		gm.collectAccounts();
		gm.collectProperties();
		gm.collectDimensionAndMetrics();
		int countDimensions = 0;
		int countMetrics = 0;
		while (gm.next()) {
			if (gm.hasCurrentDimension()) {
				countDimensions++;
			}
			if (gm.hasCurrentMetric()) {
				countMetrics++;
			}
		}
		System.out.println("Dimensions: " + countDimensions + ", metrics: " + countMetrics);
		assertTrue("No dimensions received", countDimensions > 0);
		assertTrue("No metrics received", countMetrics > 0);
	}

}
