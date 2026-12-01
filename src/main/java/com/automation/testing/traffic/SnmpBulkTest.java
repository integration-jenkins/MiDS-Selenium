package com.automation.testing.traffic;

import java.util.ArrayList;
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
import com.automation.testing.enums.TrafficServiceName;
import com.automation.testing.interfaces.CommanProcessName;
import com.automation.testing.service.BulkUploadService;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.TrafficShiftingService;
import com.automation.testing.service.UserService;
import com.automation.testing.utile.ProcessCalculationUtile;
import com.automation.testing.validation.TrafficShiftingValidation;

@Component
public class SnmpBulkTest {

	private static final Logger log = LoggerFactory.getLogger(SnmpBulkTest.class);

	private final WebDriver driver;
	private final WebDriverWait wait;
	private final UserService userService;
	private final DriverConfig driverConfig;
	private final CreateResultSheet createResultSheet;
	private final TrafficShiftingService trafficShiftingService;
	private final BulkUploadService bulkUploadService;

	public SnmpBulkTest(WebDriver driver, WebDriverWait wait, UserService userService, DriverConfig driverConfig,
			CreateResultSheet createResultSheet, TrafficShiftingService trafficShiftingService,
			BulkUploadService bulkUploadService) {
		this.driver = driver;
		this.wait = wait;
		this.userService = userService;
		this.driverConfig = driverConfig;
		this.createResultSheet = createResultSheet;
		this.trafficShiftingService = trafficShiftingService;
		this.bulkUploadService = bulkUploadService;
	}

	private ProcessCalculationUtile process = new ProcessCalculationUtile();
	private List<ProcessData> data = new ArrayList<>();

	private static Map<String, String> valMap = Map.of("2",
			"4G BBU1 UP IP,4G BBU1 UP IP contains an IPv4 value (must be treated as blank)", "3",
			"Anchor eNB IP1/4G BBU1 UP IP/gNB IP2, All three source fields blank", "4",
			"Anchor eNB IP1/4G BBU1 UP IP/gNB IP2,All three source fields contain invalid / non-IPv6 values", "5",
			"4G BBU1 UP IP,Decimal value greater than 64 blocks upload", "6",
			"Anchor eNB IP1,Decimal value exactly equal to 64 (boundary) blocks upload", "7",
			"Anchor eNB IP1,Malformed IPv6 in the highest-priority field (wrong hextet count)", "8",
			"4G BBU1 UP IP,Last hextet contains non-hexadecimal characters", "9",
			"Anchor eNB IP1/4G BBU1 UP IP/gNB IP2,Bulk upload with mixed valid and invalid source IP rows");

	private final String user = Department.CIRCLE_MW_PLANNER.getName();

	private final String BASE_PATH = "D:\\testingProject\\testing\\src\\main\\resources\\project_file\\ts_test_sheet\\";

	public void run() {

		try {
			runStep(TrafficServiceName.USER_LOGIN, () -> userService.userLogin(user), "User Login", "Issue in Login",
					null, user, null);

			runStep(TrafficServiceName.TRAFFIC_UPLOAD, () -> trafficShiftingService.openTsUpload(user),
					"Navigate To Traffic Upload", "Failed to Navigate Traffic Upload", null, user, null);

			List<BulkUploadError> list1 = new ArrayList<BulkUploadError>();
			runStep(TrafficServiceName.TRAFFIC_UPLOAD, () -> {
				boolean b = true;
				String file_path = BASE_PATH + "TS_SNMP_1.xlsx";
				try {

					b = bulkUploadService.uploadSheetWindow("DEL", file_path, list1);
					driverConfig.refreshDriver(driver);
					return b;
				} catch (Exception e) {
					e.printStackTrace();
					return false;
				}

			}, "Traffic Upload", "Failed Traffic Upload", list1, user, valMap);

			List<BulkUploadError> list2 = new ArrayList<BulkUploadError>();
			runStep(TrafficServiceName.TRAFFIC_UPLOAD, () -> {
				boolean b = true;
				String file_path = BASE_PATH + "TS_SNMP_2.xlsx";
				try {
					b = bulkUploadService.uploadSheetWindow("ASM", file_path, list2);
					driverConfig.refreshDriver(driver);
					return b;
				} catch (Exception e) {
					e.printStackTrace();
					return false;
				}

			}, "Plan Uploaded", "Plan Uploaded", list2, user, TrafficShiftingValidation.snpmValidations("positive"));

			userService.logOut(driver, wait);
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		} finally {
			createResultSheet.createResultBulkUpload("SNMP_BULK_TEST", data);
		}

	}

	private void runStep(CommanProcessName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<BulkUploadError> errors, String dep, Map<String, String> mp) {

		try {

			process.start(name.getValue(name));
			boolean result = step.get(); // run the actual process
			process.end(name.getValue(name));

			String time = process.getExecutionTime(name.getValue(name));
			log.info(name.getValue(name) + " -> " + time + " execute");

			if (result && errors == null) {
				data.add(createResultSheet.createResultData(name.getValue(name), time, true, successMsg, dep,
						name.getValue(name), name.getValue(name)));
			} else if (result && errors != null && errors.isEmpty()) {
				for (Map.Entry<String, String> valMap : mp.entrySet()) {
					data.add(createResultSheet.createResultData(name.getValue(name), time, true, successMsg, dep,
							valMap.getKey(), valMap.getValue()));
				}
			} else {
				if (errors != null && !errors.isEmpty()) {
					// multiple error rows
					for (BulkUploadError err : errors) {
						String fullMsg = "Row " + err.getRowNumber() + " → " + err.getErrorMessage();

						String attribute = mp.get(err.getRowNumber()).split(",")[0];
						String validations = mp.get(err.getRowNumber()).split(",")[1];

						data.add(createResultSheet.createResultData(name.getValue(name), time, true, fullMsg, dep,
								attribute, validations));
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

}
