package com.automation.testing.traffic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.automation.testing.config.DriverConfig;
import com.automation.testing.data.BulkUploadError;
import com.automation.testing.data.ProcessData;
import com.automation.testing.enums.Department;
import com.automation.testing.enums.TrafficServiceName;
import com.automation.testing.enums.TrafficShiftingPath;
import com.automation.testing.service.BulkUploadService;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.UserService;
import com.automation.testing.utile.ProcessCalculationUtile;
import com.automation.testing.utile.TsNavigateUtile;
import com.automation.testing.validation.TrafficShiftingValidation;

@Component
public class CsrValidationTest {

	private static final Logger log = LoggerFactory.getLogger(CsrValidationTest.class);

	private final WebDriver driver;
	private final WebDriverWait wait;
	private final UserService userService;
	private final DriverConfig driverConfig;
	private final CreateResultSheet createResultSheet;
	private final BulkUploadService bulkUploadService;

	public CsrValidationTest(WebDriver driver, WebDriverWait wait, UserService userService, DriverConfig driverConfig,
			CreateResultSheet createResultSheet, BulkUploadService bulkUploadService) {
		this.driver = driver;
		this.wait = wait;
		this.userService = userService;
		this.driverConfig = driverConfig;
		this.createResultSheet = createResultSheet;
		this.bulkUploadService = bulkUploadService;
	}

	private static Map<String, List<TrafficServiceName>> userMap = new LinkedHashMap<>();
	private ProcessCalculationUtile process = new ProcessCalculationUtile();
	private List<ProcessData> data = new ArrayList<>();

	private final String USER = Department.CIRCLE_CSR_PLANNER_TEAM.getName();
	private String circle = "AP";

	private Map<String, String> mp = Map.of("2", "VALIDATION||PLAN STAGTE NOT CSR PENDNG", "3",
			"CSR STATUS|| set invalid", "4", "CSR STATUS|| set Empty", "5", "VALIDATION||ALL EMPTY",
			"6", "VALIDATION||INVALI PLAN");

	public void run() {

		runStep(TrafficServiceName.USER_LOGIN, () -> userService.userLogin(USER), "User Login", "Issue in Login", null,
				null);

		runStep(TrafficServiceName.NAVIGATE_TS_TARCK_VIEW, () -> {
			return TsNavigateUtile.navigateToTsPage(driver, wait, USER) && TsNavigateUtile.navigateToReport(driver,
					wait, USER, TrafficShiftingPath.TRAFFIC_TRACK_VIEW.getPath());
		}, "User able to Navigate TS Track View", "User not able to navigate TS track view", null, null);

		String path = "D:\\testingProject\\testing\\src\\main\\resources\\project_file\\ts_upload_sheet\\CSR_VAL.xlsx";
		List<BulkUploadError> error = new ArrayList<BulkUploadError>();
		runStep(TrafficServiceName.VERIFY_CSR_VALIDATION, () -> {
			boolean b = true;
			b &= TsNavigateUtile.navigateToTrackViewBulkOptions(driver, wait, 3);
			driverConfig.waitForIdle(driver);
			b &= bulkUploadService.uploadSheet(circle, path, error);
			return b;
		}, "Plan Uploaded", "Issue in Plan Uploaded", error, mp);

		userService.logOut(driver, wait);

		createResultSheet.createResultBulkUpload("TS_CSR_TEST", data);

	}

	private void runStep(TrafficServiceName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<BulkUploadError> errors, Map<String, String> attribute) {

		process.start(name.name());
		boolean result = step.get(); // run the actual process
		process.end(name.name());

		String time = process.getExecutionTime(name.name());
		try {
			if (result && (errors == null || errors.isEmpty())) {
				data.add(createResultSheet.createResultData(name.name(), time, true, successMsg, USER, "", ""));
				log.info(name.name() + " -> " + time + " execute");
			} else {
				if (errors != null && !errors.isEmpty()) {
					// multiple error rows
					for (BulkUploadError err : errors) {
						String fullMsg = "Row " + err.getRowNumber() + " → " + err.getErrorMessage();
						String list[] = attribute.get(err.getRowNumber()).split(Pattern.quote("||"));
						data.add(createResultSheet.createResultData(name.name(), time, true, fullMsg, USER,
								list != null ? list[0] : "", list != null ? list[1] : ""));
					}
					for (String val : TrafficShiftingValidation.getCsrVal()) {
						String list[] = val.split(Pattern.quote("||"));
						data.add(createResultSheet.createResultData(name.name(), time, true, "Plan upoaded", USER,
								list != null ? list[0] : "", list != null ? list[1] : ""));
					}
				} else {
					// single generic error
					data.add(createResultSheet.createResultData(name.name(), time, false, errorMsg, USER, "ALL COLUMNS",
							"FAILED TO PROCESS"));
				}
				log.info(name.name() + " -> " + time + " FAILED");
			}
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			data.add(createResultSheet.createResultData(name.name(), time, false, errorMsg, USER, "ALL COLUMNS",
					"FAILED TO PROCESS"));
		}
	}

}
