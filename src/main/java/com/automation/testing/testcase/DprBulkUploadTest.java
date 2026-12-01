package com.automation.testing.testcase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.automation.testing.config.DriverConfig;
import com.automation.testing.data.BulkUploadError;
import com.automation.testing.data.ProcessData;
import com.automation.testing.enums.Department;
import com.automation.testing.enums.ProcessName;
import com.automation.testing.interfaces.CommanProcessName;
import com.automation.testing.service.BulkUploadService;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.UserService;
import com.automation.testing.utile.NavigateLocatorUtile;
import com.automation.testing.utile.ProcessCalculationUtile;

@Component
public class DprBulkUploadTest {

	private static final Logger log = LoggerFactory.getLogger(DprBulkUploadTest.class);

	private final UserService userService;
	private final WebDriverWait wait;
	private final WebDriver driver;
	private final CreateResultSheet createResultSheet;
	private final BulkUploadService bulkUploadService;
	private final DriverConfig driverConfig;

	public DprBulkUploadTest(UserService userService, WebDriverWait wait, WebDriver driver,
			CreateResultSheet createResultSheet, BulkUploadService bulkUploadService, DriverConfig driverConfig) {
		this.userService = userService;
		this.wait = wait;
		this.driver = driver;
		this.createResultSheet = createResultSheet;
		this.bulkUploadService = bulkUploadService;
		this.driverConfig = driverConfig;
	}

	private ProcessCalculationUtile process = new ProcessCalculationUtile();
	private List<ProcessData> data = new ArrayList<>();

	private final String USER = Department.CIRCLE_DINC_PARTNER.getName();
	private final String CIRCLE = "JK";
	private final String BASE_PATH = "D:\\testingProject\\testing\\src\\main\\resources\\project_file\\";

	private List<String> attributeList = List.of("RFAI OFFERED DATE SITE A", "RFAI OFFERED DATE SITE B",
			"APPLICATION_ID_SiteA", "APPLICATION_ID_SiteB", "WPC_ACCEPTANCE_ID_SiteB", "WPC_ACCEPTANCE_ID_SiteA",
			"SACFA_ID_SiteA", "SACFA_ID_SiteB", "Material Type Site A", "Material Type Site B", "TSP Ref No Site A",
			"TSP Ref No Site B", "Material Delivery Status", "RFAI SURVEY STATUS SITE A", "SR DATE SITE B",
			"SR DATE SITE A", "SO RELEASED DATE SITE A", "SO RELEASED DATE SITE B", "RFAI SURVEY STATUS SITE B",

			"VISIBLE IN NMS", "WPC_ACCEPTANCE_DATE_SiteA", "WPC_ACCEPTANCE_DATE_SiteB",
			"SACFA_APPLIED_DATE_CIRCLE_SiteA", "DELIVERY DATE AT SITE A", "DELIVERY DATE AT SITE B",
			"MATERIAL DISPATCHED DATE A", "MATERIAL DISPATCHED DATE B", "MO Date Site A", "MO Date Site B",
			"SITE A INSTALLATION DATE", "SITE B INSTALLATION DATE", "Alignment Date", "SACFA_APPLIED_DATE_CIRCLE_SiteB",
			"PRI ISSUE CATEGORY", "PRI SITE ID", "PRI OPEN DATE", "PRI CLOSE DATE", "CIRCLE_REMARK_1",
			"CIRCLE_REMARK_2", "CENTRAL_REMARK_1", "CENTRAL_REMARK_2");

	public void run() {

		try {

			runStep(ProcessName.USER_LOGIN, () -> userService.userLogin(USER), "User able to login",
					"Failed to user login", null, USER, null);

			runStep(ProcessName.NAVIGATE_TO_DPR_BULK_UPLOAD,
					() -> NavigateLocatorUtile.navigateToDPRPlanUpload(driver, wait), "User able to dpr bulk upload",
					"Failed to open dpr bulk upload page", null, USER, null);

			for (String fileName : List.of("DPR_1", "DPR_2", "DPR_3")) {

				String file_path = BASE_PATH + fileName + ".xlsx";
				List<BulkUploadError> error = new ArrayList<BulkUploadError>();

				runStep(ProcessName.MIDS_DPR_UPLOAD,
						() -> bulkUploadService.uploadSheetWindow(CIRCLE, file_path, error),
						"User able to dpr bulk upload", "Failed to open dpr bulk upload page", error, USER,
						validation(fileName));
				driverConfig.refreshDriver(driver);

			}

			userService.logOut(driver, wait);
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		} finally {
			createResultSheet.createResultBulkUpload("DprBulkUpload", data);
		}

	}

	private void runStep(CommanProcessName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<BulkUploadError> errors, String dep, Map<String, String> validationMap) {

		try {

			process.start(name.getValue(name));
			boolean result = step.get(); // run the actual process
			process.end(name.getValue(name));

			String time = process.getExecutionTime(name.getValue(name));
			log.info(name.getValue(name) + " -> " + time + " execute");

			if (result && errors == null) {
				data.add(createResultSheet.createResultData(name.getValue(name), time, true, successMsg, dep, "", ""));

			} else if (result && errors != null && errors.isEmpty()) {
				for (String attribute : attributeList) {
					data.add(createResultSheet.createResultData(name.getValue(name), time, true,
							"Plan upload, and plan not changes", dep, attribute, "set empty"));
				}

				for (String attribute : attributeList) {
					data.add(createResultSheet.createResultData(name.getValue(name), time, true,
							"Plan upload successfully", dep, attribute, "Valid value."));
				}
			} else {
				if (errors != null && !errors.isEmpty()) {
					// multiple error rows
					for (BulkUploadError err : errors) {
						String fullMsg = "Row " + err.getRowNumber() + " → " + err.getErrorMessage();

						String attribute = validationMap.get(err.getRowNumber()) != null
								? validationMap.get(err.getRowNumber())
								: "";

						String val = attribute.toLowerCase().contains("date") ? "set old date" : "set invalid input";

						data.add(createResultSheet.createResultData(name.getValue(name), time, true, fullMsg, dep,
								attribute, val));
					}
				} else {
					// single generic error
					data.add(createResultSheet.createResultData(name.getValue(name), time, false, errorMsg, dep,
							"ALL COLUMNS", "FAILED TO PROCESS"));
				}
				log.info(name.getValue(name) + " -> " + time + " FAILED");
			}
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}
	}

	private Map<String, String> validation(String fileName) {

		switch (fileName) {
		case "DPR_1":
			return Map.ofEntries(Map.entry("3", "RFAI OFFERED DATE SITE A"), Map.entry("4", "RFAI OFFERED DATE SITE B"),
					Map.entry("5", "APPLICATION_ID_SiteA"), Map.entry("6", "APPLICATION_ID_SiteB"),
					Map.entry("7", "WPC_ACCEPTANCE_ID_SiteB"), Map.entry("8", "WPC_ACCEPTANCE_ID_SiteA"),
					Map.entry("9", "SACFA_ID_SiteA"), Map.entry("10", "SACFA_ID_SiteB"),
					Map.entry("11", "Material Type Site A"), Map.entry("12", "Material Type Site B"),
					Map.entry("13", "TSP Ref No Site A"), Map.entry("14", "TSP Ref No Site B"),
					Map.entry("15", "Material Delivery Status"), Map.entry("16", "RFAI SURVEY STATUS SITE A"),
					Map.entry("17", "SR DATE SITE B"), Map.entry("18", "SR DATE SITE A"),
					Map.entry("19", "SO RELEASED DATE SITE A"), Map.entry("20", "SO RELEASED DATE SITE B"),
					Map.entry("21", "RFAI SURVEY STATUS SITE B"));
		case "DPR_2":
			return Map.ofEntries(Map.entry("3", "VISIBLE IN NMS"), Map.entry("4", "WPC_ACCEPTANCE_DATE_SiteA"),
					Map.entry("5", "WPC_ACCEPTANCE_DATE_SiteB"), Map.entry("6", "SACFA_APPLIED_DATE_CIRCLE_SiteA"),
					Map.entry("7", "DELIVERY DATE AT SITE A"), Map.entry("8", "DELIVERY DATE AT SITE B"),
					Map.entry("9", "MATERIAL DISPATCHED DATE A"), Map.entry("10", "MATERIAL DISPATCHED DATE B"),
					Map.entry("11", "MO Date Site A"), Map.entry("12", "MO Date Site B"),
					Map.entry("13", "SITE A INSTALLATION DATE"), Map.entry("14", "SITE B INSTALLATION DATE"),
					Map.entry("15", "Alignment Date"), Map.entry("16", "SACFA_APPLIED_DATE_CIRCLE_SiteB"),
					Map.entry("17", "PRI ISSUE CATEGORY"), Map.entry("18", "PRI SITE ID"),
					Map.entry("19", "PRI OPEN DATE"), Map.entry("20", "PRI CLOSE DATE"));
		case "DPR_3":
			return Map.ofEntries(Map.entry("", ""));

		default:
			throw new IllegalArgumentException("Unexpected value: " + fileName);
		}

	}

}
