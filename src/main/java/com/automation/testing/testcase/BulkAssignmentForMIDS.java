package com.automation.testing.testcase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.automation.testing.config.DriverConfig;
import com.automation.testing.data.BulkUploadError;
import com.automation.testing.data.ProcessData;
import com.automation.testing.enums.BulkUploadPath;
import com.automation.testing.enums.Department;
import com.automation.testing.enums.DismantleName;
import com.automation.testing.enums.ProcessName;
import com.automation.testing.enums.TrafficServiceName;
import com.automation.testing.enums.TrafficShiftingPath;
import com.automation.testing.interfaces.CommanProcessName;
import com.automation.testing.service.BulkUploadService;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.DprPlanCompletionService;
import com.automation.testing.service.UserService;
import com.automation.testing.sourcecredentials.UserDetails;
import com.automation.testing.utile.DismantleNavigationUtile;
import com.automation.testing.utile.MidsUtile;
import com.automation.testing.utile.ProcessCalculationUtile;
import com.automation.testing.utile.TsNavigateUtile;
import com.automation.testing.validation.BulkAssignmentDataValidation;
import com.automation.testing.validation.NewDeployBulkValidation;
import com.automation.testing.validation.TrafficShiftingValidation;

@Component
public class BulkAssignmentForMIDS {

	private static final Logger log = LoggerFactory.getLogger(BulkAssignmentForMIDS.class);

	private final UserService userService;
	private final WebDriverWait wait;
	private final WebDriver driver;
	private final CreateResultSheet createResultSheet;
	private final BulkUploadService bulkUploadService;
	private final DriverConfig driverConfig;

	public BulkAssignmentForMIDS(UserService userService, WebDriverWait wait, WebDriver driver,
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

	private List<String> userList = UserDetails.getAllUserList();
	private Map<ProcessName, Map<String, List<String>>> attributeMap = NewDeployBulkValidation.getValidations();
	private Map<TrafficServiceName, Map<String, String>> attribute = TrafficShiftingValidation.getBulkOptionTest();
	private static final String BASE_PATH = "D:\\testingProject\\testing\\src\\main\\resources\\project_file\\";
	private static Map<String, Map<String, BulkUploadError>> attributeDismantleMap = CreateResultSheet
			.getDismantleValidation(BASE_PATH + "dismantle\\DISMANTLE_VALIDATIONS.csv");

	private final String NEW_DEP_SHEET_PATH = BASE_PATH + "new_dep_bulk_sheet\\BULK_ASSIGNMENT.xlsx";
	private final String TS_PATH = BASE_PATH + "ts_upload_sheet\\TS_BULK_ASSIGNMENT.xlsx";
	private final String DISMANTLE_PATH = BASE_PATH + "dismantle\\DISMANTLE_BULK_ASSIGNMENT.xlsx";
	private final String CIRCLE = "JK";

	private final String POSITIVE_SHEETS_BASE_PATH = "D:\\testingProject\\testing\\src\\main\\resources\\project_file\\bulk_assignment\\";

	private static List<Map<String, List<List<String>>>> planStageMapList = new ArrayList<Map<String, List<List<String>>>>();

	public void run() {

		log.info("Data Generation Start.....");
		planStageMapList = BulkAssignmentDataValidation.getReportValidations();
		log.info("Data is generated Now start to validate...");

		for (String user : userList) {
			try {
				runStep(ProcessName.USER_LOGIN, () -> userService.userLogin(user), "User able to login",
						"Failed to user login", null, user, null);

				if (UserDetails.getUserDepList().contains(user)) {
					log.info(user + "End New New Deployment");
					newDeploymentAssignment(user, ProcessName.NEW_DEPLOYMENT_BULK_ASSIGNMENT, planStageMapList.get(0));
					log.info(user + "End New DEployment");
					driverConfig.refreshDriver(driver);
				}

//				if (UserDetails.getUserDepListForTS().contains(user)) {
//					log.info(user + "Start Traffic Shifting");
//					tsAssignment(user, planStageMapList.get(1));
//					log.info(user + "End Traffic Shifting");
//					driverConfig.refreshDriver(driver);
//				}
//
//				if (UserDetails.getUserDepListForDismantle().contains(user)) {
//					log.info(user + "Start Dismantle");
//					dismantleAssignment(user, planStageMapList.get(2));
//					log.info(user + "End Dismantle");
//					driverConfig.refreshDriver(driver);
//				}

				userService.logOut(driver, wait);
			} catch (Exception e) {
				// TODO: handle exception
				e.printStackTrace();
			} finally {
				createResultSheet.createResultBulkUpload("BulkAssign_" + user, data);
				log.info(user + " Report is generatede....");
			}

		}

		createResultSheet.createResultBulkUpload("BulkAssignmentALL", data);

	}

	public void newDeploymentAssignment(String user, ProcessName name, Map<String, List<List<String>>> map) {

		List<BulkUploadError> errorList = new ArrayList<>();
		try {
			runStep(name, () -> {
				boolean b = true;
				b &= MidsUtile.clickElement(wait, BulkUploadPath.MW_PLAN_TRACKING_BULK_UPLOAD_OPTIONS.getPath());
				String path = "/html/body/div[3]/app-layout-left-hybrid/div[3]/vaadin-vertical-layout/vaadin-vertical-layout[1]/vaadin-horizontal-layout[4]/vaadin-horizontal-layout/vaadin-horizontal-layout/vaadin-button[1]";
				b &= MidsUtile.clickElement(wait, path);
				b &= bulkUploadService.uploadSheetForLargeData(CIRCLE, NEW_DEP_SHEET_PATH, errorList);
				driverConfig.refreshDriver(driver);
				return b;
			}, "Attribute Verified", "Issue in" + name + "bulk upload", errorList, user,
					attributeMap.get(ProcessName.BULK_ASSIGNMENT));

			UserDetails.getUserDepList().size();

//			for (String assignUser : UserDetails.getUserDepList()) {
//
//				String key = user + "_to_" + assignUser;
//				List<String> validList = new ArrayList<>();
//				for (List<String> list : map.get(key)) {
//					String message = "Plan id [" + list.get(1) + "] At Stage [" + list.get(2) + "]";
//					validList.add(message);
//				}
//
//				List<BulkUploadError> errorListPvt = new ArrayList<>();
//
//				String file_path = POSITIVE_SHEETS_BASE_PATH + "NEW_DEPLOYMENT\\" + user + "_to_" + assignUser
//						+ ".xlsx";
//
//				log.info("[" + idx + "/" + n + "] : " + user + " : assignment - " + key);
//				idx++;
//
//				runStep(name.name(), () -> {
//					boolean b = true;
//					b &= MidsUtile.clickElement(wait, BulkUploadPath.MW_PLAN_TRACKING_BULK_UPLOAD_OPTIONS.getPath());
//					String path = "/html/body/div[3]/app-layout-left-hybrid/div[3]/vaadin-vertical-layout/vaadin-vertical-layout[1]/vaadin-horizontal-layout[4]/vaadin-horizontal-layout/vaadin-horizontal-layout/vaadin-button[1]";
//					b &= MidsUtile.clickElement(wait, path);
//					b &= bulkUploadService.uploadSheetForLargeData(CIRCLE, file_path, errorListPvt);
//					driverConfig.refreshDriver(driver);
//					return b;
//				}, "Attribute Verified", "Issue in" + name + "bulk upload", errorListPvt, user, validList, key);
//			}

		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}

		driverConfig.refreshDriver(driver);
		driverConfig.waitForIdle(driver);

	}

	public void tsAssignment(String user, Map<String, List<List<String>>> map) {

		runStep(TrafficServiceName.NAVIGATE_TS_TARCK_VIEW, () -> {
			return TsNavigateUtile.navigateToTsPage(driver, wait, user) && TsNavigateUtile.navigateToReport(driver,
					wait, user, TrafficShiftingPath.TRAFFIC_TRACK_VIEW.getPath());
		}, "User able to Navigate TS Track View", "User not able to navigate TS track view", null, user, null);

		try {

			List<BulkUploadError> error = new ArrayList<>();
			Map<String, String> list_1 = attribute.get(TrafficServiceName.BULK_ASSIGNMENT);
			runStepTs(TrafficServiceName.BULK_ASSIGNMENT_FOR_TS, () -> {
				boolean b = true;
				b &= TsNavigateUtile.navigateToTrackViewBulkOptions(driver, wait,
						user.equalsIgnoreCase(Department.CIRCLE_FTTH_TEAM.getName()) ? 3 : 2);
				driverConfig.waitForIdle(driver);
				b &= bulkUploadService.uploadSheet(CIRCLE, TS_PATH, error);
				driverConfig.refreshDriver(driver);
				return b;
			}, "Plan Uploaded", "Issue in Plan Uploaded", error, user, list_1);

			Integer idx = 1;
			Integer n = UserDetails.getUserDepListForTS().size();

			for (String assignUser : UserDetails.getUserDepListForTS()) {

				String key = user + "_to_" + assignUser;
				List<String> validList = new ArrayList<>();
				for (List<String> list : map.get(key)) {
					String message = "Plan id [" + list.get(1) + "] At Stage [" + list.get(2) + "]";
					validList.add(message);
				}

				List<BulkUploadError> errorListPvt = new ArrayList<>();

				String file_path = POSITIVE_SHEETS_BASE_PATH + "TRAFFIC_SHIFTING\\" + user + "_to_" + assignUser
						+ ".xlsx";

				log.info(idx + "/" + n + "] : " + user + " : assignment - " + key);
				idx++;

				runStep(TrafficServiceName.BULK_ASSIGNMENT_FOR_TS.name(), () -> {
					boolean b = true;
					b &= TsNavigateUtile.navigateToTrackViewBulkOptions(driver, wait,
							user.equalsIgnoreCase(Department.CIRCLE_FTTH_TEAM.getName()) ? 3 : 2);
					driverConfig.waitForIdle(driver);
					b &= bulkUploadService.uploadSheetForLargeData(CIRCLE, file_path, errorListPvt);
					driverConfig.refreshDriver(driver);
					return b;
				}, "Attribute Verified", "Issue in" + key + "bulk upload", errorListPvt, user, validList, key);
			}

		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}

	}

	public void dismantleAssignment(String user, Map<String, List<List<String>>> map) {

		// 2. NAVIGATE TO DISMNATLE TRACK PAGE
		runStep(DismantleName.NAVIGATE_TO_DISMANTLE_UPLOAD, () -> {
			boolean b = true;
			b &= DismantleNavigationUtile.openDismantleInfo(driver, wait, user);
			b &= DismantleNavigationUtile.openReport(driver, wait, user, DismantleName.TRACK);
			return b;
		}, "Bulk upload options open", "Failed to open Bulk upload option", null, user, null);

		List<BulkUploadError> error = new ArrayList<>();

		runStep(DismantleName.BULK_ASSIGNMENT_FOR_DISMANTLE, () -> {
			boolean b = true;
			try {
				Thread.sleep(1000);
				b &= DismantleNavigationUtile.openBulkOptions(DismantleNavigationUtile.idxForBulkAssignment(user),
						driver, wait);
				b &= bulkUploadService.uploadSheet(CIRCLE, DISMANTLE_PATH, error);
				driverConfig.refreshDriver(driver);
			} catch (Exception e) {
				// TODO: handle exception
				Thread.currentThread().interrupt();
			}
			return b;
		}, "Sheet uploaded", "Failed at Bulk Upload", error, user);

		Integer idx = 1;
		Integer n = UserDetails.getUserDepListForDismantle().size();

		for (String assignUser : UserDetails.getUserDepListForDismantle()) {

			String key = user + "_to_" + assignUser;
			List<String> validList = new ArrayList<>();
			for (List<String> list : map.get(key)) {
				String message = "Plan id [" + list.get(1) + "] At Stage [" + list.get(2) + "]";
				validList.add(message);
			}

			List<BulkUploadError> errorListPvt = new ArrayList<>();

			String file_path = POSITIVE_SHEETS_BASE_PATH + "DISMANTLE\\" + user + "_to_" + assignUser + ".xlsx";

			log.info(idx + "/" + n + "] : " + user + " : assignment - " + key);
			idx++;

			runStep(DismantleName.NAVIGATE_TO_DISMANTLE_UPLOAD.name(), () -> {
				boolean b = true;
				b &= DismantleNavigationUtile.openBulkOptions(DismantleNavigationUtile.idxForBulkAssignment(user),
						driver, wait);
				b &= bulkUploadService.uploadSheetForLargeData(CIRCLE, file_path, errorListPvt);
				driverConfig.refreshDriver(driver);
				return b;
			}, "Attribute Verified", "Issue in" + key + "bulk upload", errorListPvt, user, validList, key);
		}

	}

	private void runStep(CommanProcessName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<BulkUploadError> errors, String dep, Map<String, List<String>> attribute) {

		try {

			process.start(name.getValue(name));
			boolean result = step.get(); // run the actual process
			process.end(name.getValue(name));

			String time = process.getExecutionTime(name.getValue(name));

			if (result && (errors == null || errors.isEmpty())) {
				data.add(createResultSheet.createResultData(name.getValue(name), time, true, successMsg, dep, "", ""));
				log.info(name.getValue(name) + " -> " + time + " execute");
			} else {
				if (errors != null && !errors.isEmpty()) {
					// multiple error rows
					for (BulkUploadError err : errors) {
						String fullMsg = "Row " + err.getRowNumber() + " → " + err.getErrorMessage();
						List<String> list = attribute.get(err.getRowNumber()) != null
								? attribute.get(err.getRowNumber())
								: List.of();
						String rowNumber = "";
						String errorMessage = "";

						if (list != null && list.size() > 0) {
							rowNumber = list.get(0);
						}

						if (list != null && list.size() > 1) {
							errorMessage = list.get(1);
						}

						data.add(createResultSheet.createResultData(name.getValue(name), time, true, fullMsg, dep,
								rowNumber, errorMessage));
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
			createResultSheet.createResultBulkUpload("BulkUploadTest", data);
		}
	}

	private void runStepTs(TrafficServiceName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<BulkUploadError> errors, String dep, Map<String, String> attribute) {

		process.start(name.name());
		boolean result = step.get(); // run the actual process
		process.end(name.name());

		String time = process.getExecutionTime(name.name());
		try {
			if (result && (errors == null || errors.isEmpty())) {
				data.add(createResultSheet.createResultData(name.name(), time, true, successMsg, dep, "", ""));
				log.info(name.name() + " -> " + time + " execute");
			} else {
				if (errors != null && !errors.isEmpty()) {
					// multiple error rows
					for (BulkUploadError err : errors) {
						String fullMsg = "Row " + err.getRowNumber() + " → " + err.getErrorMessage();
						String list[] = attribute.get(err.getRowNumber()).split(Pattern.quote("||"));
						data.add(createResultSheet.createResultData(name.name(), time, true, fullMsg, dep,
								list != null ? list[0] : "", list != null ? list[1] : ""));
					}
				} else {
					// single generic error
					data.add(createResultSheet.createResultData(name.name(), time, false, errorMsg, dep, "ALL COLUMNS",
							"FAILED TO PROCESS"));
				}
				log.info(name.name() + " -> " + time + " FAILED");
			}
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			data.add(createResultSheet.createResultData(name.name(), time, false, errorMsg, dep, "ALL COLUMNS",
					"FAILED TO PROCESS"));
		}
	}

	private void runStep(DismantleName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<BulkUploadError> errors, String dep) {

		try {

			process.start(name.name());
			boolean result = step.get(); // run the actual process
			process.end(name.name());

			String time = process.getExecutionTime(name.name());

			if (result && errors == null) {
				data.add(createResultSheet.createResultData(name.name(), time, true, successMsg, dep, "", ""));
				log.info(name.name() + " -> " + time + " execute");
			} else if (errors != null) {

				Map<String, BulkUploadError> attribute = attributeDismantleMap
						.get(DismantleName.DISMANTLE_BULK_ASSIGNMENT.name());

				if (errors != null && !errors.isEmpty()) {
					// multiple error rows
					for (BulkUploadError err : errors) {
						String fullMsg = "Row " + err.getRowNumber() + " → " + err.getErrorMessage();
						log.info("Message = " + fullMsg);
						String column = attribute != null ? attribute.get(err.getRowNumber()).getRowNumber() : "";
						String validation = attribute != null ? attribute.get(err.getRowNumber()).getErrorMessage()
								: "";

						data.add(createResultSheet.createResultData(name.name(), time, true, fullMsg, dep, column,
								validation));
					}
				} else {
					// single generic error
					for (Map.Entry<String, BulkUploadError> i : attribute.entrySet()) {
						String column = i.getValue().getRowNumber();
						String validation = i.getValue().getErrorMessage();
						data.add(createResultSheet.createResultData(name.name(), time, false,
								"FAILED TO UPLOAD " + name.name(), dep, column, validation));
					}

				}
				log.info(name.name() + " -> " + time + " FAILED");
			} else {
				data.add(createResultSheet.createResultData(name.name(), time, false, errorMsg, dep, "STEP VALIDATOPN",
						"FAILED"));
			}
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}
	}

	private void runStep(String name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<BulkUploadError> errors, String user, List<String> validList, String column) {

		try {

			process.start(name);
			boolean result = step.get(); // run the actual process
			process.end(name);

			String time = process.getExecutionTime(name);

			Map<Integer, String> errorMap = new HashMap<Integer, String>();
			for (BulkUploadError error : errors) {
				errorMap.put(Integer.parseInt(error.getRowNumber()), error.getErrorMessage());
			}

			if (result && errors == null) {
				data.add(createResultSheet.createResultData(name, time, true, successMsg, user, "", ""));
				log.info(name + " -> " + time + " execute");
			} else if (errors != null) {

				Integer idx = 2;
				for (String attributeValidation : validList) {

					boolean test = errorMap.get(idx) != null ? false : true;

					String fullMsg = "Row " + idx + " → " + (!test ? errorMap.get(idx) : " Plan Uploaded");

					log.info("Message = " + fullMsg);

					data.add(createResultSheet.createResultData(name, time, test, fullMsg, user, column,
							attributeValidation));
					idx++;
				}

				log.info(name + " -> " + time + " FAILED");
			} else {
				data.add(createResultSheet.createResultData(name, time, false, errorMsg, user, "STEP VALIDATOPN",
						"FAILED"));
			}
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}

	}

}
