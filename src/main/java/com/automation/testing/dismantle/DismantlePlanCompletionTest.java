package com.automation.testing.dismantle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.automation.testing.config.DriverConfig;
import com.automation.testing.data.BulkUploadError;
import com.automation.testing.data.ProcessData;
import com.automation.testing.data.WebElementContex;
import com.automation.testing.enums.Department;
import com.automation.testing.enums.DismantleName;
import com.automation.testing.enums.DismantlePath;
import com.automation.testing.interfaces.XPathConstant;
import com.automation.testing.service.BulkUploadService;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.UserService;
import com.automation.testing.utile.DismantleNavigationUtile;
import com.automation.testing.utile.MidsUtile;
import com.automation.testing.utile.ProcessCalculationUtile;

@Component
public class DismantlePlanCompletionTest {

	private static final Logger log = LoggerFactory.getLogger(DismantlePlanCompletionTest.class);

	private final WebDriver driver;
	private final WebDriverWait wait;
	private final UserService userService;
	private final DriverConfig driverConfig;
	private final CreateResultSheet createResultSheet;
	private final BulkUploadService bulkUploadService;
	private final WebElementContex webContex;

	public DismantlePlanCompletionTest(WebDriver driver, WebDriverWait wait, UserService userService,
			DriverConfig driverConfig, CreateResultSheet createResultSheet, BulkUploadService bulkUploadService) {
		this.driver = driver;
		this.wait = wait;
		this.userService = userService;
		this.driverConfig = driverConfig;
		this.createResultSheet = createResultSheet;
		this.bulkUploadService = bulkUploadService;
		this.webContex = new WebElementContex(driver, wait, driverConfig);
	}

	private ProcessCalculationUtile process = new ProcessCalculationUtile();
	private List<ProcessData> data = new ArrayList<>();
	private String circle = "HAR";
	private String linkId = "FTBRZY201-FTBRZY302";
	private String FILE_PATH = "D:\\testingProject\\testing\\src\\main\\resources\\project_file\\dismantle\\PLAN_UPLOAD.xlsx";

	public void run() {

		// 1. User login & upload Dismantle plan
//		uploadDismantlePlan(Department.CIRCLE_MW_PLANNER.getName());

		// 2. Operation User login & do-able status
//		doAbleAndTsSiteDetails(Department.CIRCLE_OPERATION_TEAM.getName());

		// 3. Planner login for TS confirmation pending
		confirmTsSite(Department.CIRCLE_MW_PLANNER.getName());

		// 4. Operation fill Ts & IWan Status
//		completeTsAndIwanStatus(Department.CIRCLE_OPERATION_TEAM.getName());

	}

	private void completeTsAndIwanStatus(String user) {
		// TODO Auto-generated method
		login(user);

		runStep(DismantleName.PLAN_COMPLATION, () -> {
			boolean b = true;
			try {
				WebElement tsButton = MidsUtile.findShadowElement(driver,
						"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-vertical-layout:nth-child(1) > vaadin-vertical-layout:nth-child(2) > vaadin-form-layout:nth-child(2) > vaadin-combo-box:nth-child(14)",
						XPathConstant.INPUT, "input[placeholder='Traffic Shifting Status']");

				b &= MidsUtile.fillElementValue(tsButton, "Completed");

				save();
			} catch (Exception e) {
				// TODO: handle exception
				e.printStackTrace();
				b = false;
			} finally {
				userService.logOut(driver, wait);
			}
			return b;
		}, "User fill TS status", "Failed to fill Ts status", user, null);

	}

	private void uploadDismantlePlan(String user) {

		runStep(DismantleName.USER_LOGIN, () -> userService.userLogin(user), "User Login", "Failed to user login", user,
				null);

		runStep(DismantleName.NAVIGATE_TO_DISMANTLE_UPLOAD,
				() -> DismantleNavigationUtile.openDismantleInfo(driver, wait, user)
						&& DismantleNavigationUtile.openReport(driver, wait, user, DismantleName.UPLOAD),
				"Navigate to Dismantle Upload page", "Failed to navigate Dismantle upload page", user, null);

		List<BulkUploadError> error = new ArrayList<BulkUploadError>();
		runStep(DismantleName.BULK_UPLOAD_TEST, () -> {
			boolean b = true;

			b &= bulkUploadService.uploadSheetWindow(circle, FILE_PATH, error);

			driverConfig.refreshDriver(driver);
			driverConfig.waitForIdle(driver);

			return b;
		}, "Plan Uploaded", "Failed To upload plan", user, error);

		userService.logOut(driver, wait);
	}

	private boolean confirmTsSite(String user) {
		// TODO Auto-generated method stub
		try {

			login(user);

			runStep(DismantleName.PLAN_ASSIGNMENT, () -> DismantleUtile.assignPlanToUser(webContex, user, linkId),
					"Planner assign plan to Planner", "Failed to assign plan to planner login", user, null);

			openPlan(user, 3);

			runStep(DismantleName.TS_COMPLETION_PROCESS, () -> {
				return MidsUtile.clickElement(wait,
						"//*[@id=\"overlay\"]/flow-component-renderer/div/vaadin-vertical-layout/vaadin-vertical-layout/vaadin-vertical-layout/vaadin-horizontal-layout/vaadin-vertical-layout[3]/vaadin-horizontal-layout/vaadin-checkbox[1]")
						&& MidsUtile.clickElement(wait,
								"//*[@id=\"overlay\"]/flow-component-renderer/div/vaadin-vertical-layout/vaadin-horizontal-layout[2]/vaadin-button[1]");

			}, "TS Confirmation details", "Failed to TS confirm details", user, null);

			userService.logOut(driver, wait);
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return false;
		}
		return true;

	}

	private void doAbleAndTsSiteDetails(String user) {
		login(user);
		openPlan(user, 2);
		// fill do-able status
		runStep(DismantleName.DO_ABLE_STATUS, () -> DismantleUtile.doAbleStatus(webContex), "Do-Able status is filed",
				"Failed to fill do-able status", user, null);

		// add sites
		String site = linkId.split("-")[0];
		runStep(DismantleName.DO_ABLE_STATUS, () -> DismantleUtile.addSiteDetails(webContex, site),
				"Ts Site details filed", "Failed to fill TS Site Details", user, null);

		userService.logOut(driver, wait);
	}

	private void login(String user) {
		runStep(DismantleName.USER_LOGIN, () -> userService.userLogin(user), "User Login", "Failed to user login", user,
				null);

		runStep(DismantleName.TRACK,
				() -> DismantleNavigationUtile.openDismantleInfo(driver, wait, user)
						&& DismantleNavigationUtile.openReport(driver, wait, user, DismantleName.TRACK),
				"Navigate to Dismantle Track page", "Failed to navigate Dismantle Track page", user, null);
	}

	private void openPlan(String user, Integer idx) {
		runStep(DismantleName.OPEN_PLAN, () -> {
			boolean b = true;
			try {
				boolean isSearched = MidsUtile.filterPlans(driver, wait,
						DismantlePath.DISMANTLE_SEARCH_BY_LINK_ID.getPath(), linkId);
				driverConfig.waitForIdle(driver);

				String gearBtn = "(//vaadin-grid-cell-content[normalize-space()='" + linkId + "'])[1]"
						+ "/preceding-sibling::vaadin-grid-cell-content[10]//vaadin-button";

				// network button of the same row, if that is the one you need
				String networkBtn = "(//vaadin-grid-cell-content[normalize-space()='" + linkId + "'])[1]"
						+ "/preceding-sibling::vaadin-grid-cell-content[9]//vaadin-button";

				if (isSearched) {
					log.info("{} Plan found", linkId);
					MidsUtile.clickAndVerify(driver, idx == 2 ? gearBtn : networkBtn, networkBtn, 5);

					driverConfig.waitForIdle(driver);
					log.info("{} Plan Opened", linkId);
				} else {
					log.error("{} Plan Not found", linkId);
					return false;
				}

			} catch (Exception e) {
				// TODO: handle exception
				e.printStackTrace();
			}
			return b;

		}, "Open plan", "Failed to open plan", user, null);
	}

	private void save() {
		try {
			String cssSelectorForHost1 = "body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-vertical-layout:nth-child(1) > vaadin-horizontal-layout:nth-child(1) > vaadin-horizontal-layout:nth-child(2) > vaadin-button:nth-child(2)";
			WebElement element = MidsUtile.findShadowElement(driver, cssSelectorForHost1, "#button");
			Thread.sleep(300);
			MidsUtile.onClick(driver, wait, element);
			driverConfig.waitForIdle(driver);
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}
	}

	private void runStep(DismantleName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			String department, List<BulkUploadError> errors) {

		process.start(name.name());
		Boolean result = step.get();
		driverConfig.waitForIdle(driver);
		process.end(name.name());

		String time = process.getExecutionTime(name.name());

		if (errors == null) {
			data.add(createResultSheet.createResultData(name.name(), time, result, result ? successMsg : errorMsg,
					department));
			log.info(name.name() + " -> " + time + " execute : " + result);
		} else if (errors != null && !errors.isEmpty()) {
			for (BulkUploadError err : errors) {
				String fullMsg = "Row " + err.getRowNumber() + " → " + err.getErrorMessage();
				log.info("Message = {}", fullMsg);
				data.add(createResultSheet.createResultData(name.name(), time, result, fullMsg, department));
			}
		}

	}

}
