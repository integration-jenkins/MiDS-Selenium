package com.automation.testing.dismantle;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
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
import com.automation.testing.data.ProcessData;
import com.automation.testing.data.TestStatusData;
import com.automation.testing.enums.Department;
import com.automation.testing.enums.DismantleName;
import com.automation.testing.enums.DismantlePath;
import com.automation.testing.interfaces.XPathConstant;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.UserService;
import com.automation.testing.sourcecredentials.UserDetails;
import com.automation.testing.utile.DismantleNavigationUtile;
import com.automation.testing.utile.MidsUtile;
import com.automation.testing.utile.ProcessCalculationUtile;

@Component
public class DismantleManualAssignment {

	private static final Logger log = LoggerFactory.getLogger(DismantleManualAssignment.class);

	private final UserService userService;
	private final CreateResultSheet createResultSheet;
	private final ExecutorService executorService;
	private final DriverConfig driverConfig;

	public DismantleManualAssignment(UserService userService, DriverConfig driverConfig,
			CreateResultSheet createResultSheet, ExecutorService executorService) {
		this.userService = userService;
		this.createResultSheet = createResultSheet;
		this.executorService = executorService;
		this.driverConfig = driverConfig;
	}

	private List<String> planStages = List.of("IWAN TS Pending", "Cancelled",
			"Deloading SR Completed / NMS Deletion Completed", "Deloading SR Completed / NMS Deletion Pending",
			"Deloading SR Pending / NMS Deletion Pending", "Dismantle Do-able Status Pending",
			"Material Dismantle Pending", "Material Survey Pending", "Partner Allocation Pending",
			"Request For Cancellation", "Site A + Site B Access Issue",
			"Site A Access Issue / Site B Material Dismantle Done",
			"Site A Access Issue / Site B Material Dismantle Pending",
			"Site A Access Issue / Site B Material Survey Pending",
			"Site A Material Dismantle Done / Site B Access Issue",
			"Site A Material Dismantle Done / Site B Material Dismantle Pending",
			"Site A Material Dismantle Done / Site B Material Survey Pending",
			"Site A Material Dismantle Pending / Site B Access Issue",
			"Site A Material Dismantle Pending / Site B Material Dismantle Done",
			"Site A Material Dismantle Pending / Site B Material Survey Pending",
			"Site A Material Survey Pending / Site B Access Issue",
			"Site A Material Survey Pending / Site B Material Dismantle Done", "Traffic Active",
			"TS Confirmation Pending", "TS Release Pending");

	private Map<String, List<String>> userAllocationList = new LinkedHashMap<>() {
		/**
		 * 
		 */
		private static final long serialVersionUID = 1L;

		{
			put(Department.CIRCLE_MW_PLANNER.getName(),
					List.of(Department.CIRCLE_MW_PLANNER.getName(), Department.CIRCLE_DEPLOYMENT_TEAM.getName(),
							Department.CIRCLE_OPERATION_TEAM.getName(), Department.CIRCLE_DINC_PARTNER.getName()));

			put(Department.CIRCLE_DEPLOYMENT_TEAM.getName(),
					List.of(Department.CIRCLE_DEPLOYMENT_TEAM.getName(), Department.CIRCLE_DINC_PARTNER.getName()));

			put(Department.CIRCLE_OPERATION_TEAM.getName(),
					List.of(Department.CIRCLE_OPERATION_TEAM.getName(), Department.CIRCLE_DEPLOYMENT_TEAM.getName()));

			put(Department.CIRCLE_DINC_PARTNER.getName(), List.of(Department.CIRCLE_DINC_PARTNER.getName()));

			put(Department.CIRCLE_B2B_TEAM.getName(), List.of(Department.CIRCLE_B2B_TEAM.getName()));

		}
	};

	public void run() {

		for (Map.Entry<String, List<String>> i : userAllocationList.entrySet()) {

			executorService.submit(() -> {
				String user = i.getKey();
				List<String> assignUserList = i.getValue();

				Thread.currentThread().setName(user);

				ProcessCalculationUtile process = new ProcessCalculationUtile();
				List<ProcessData> data = new ArrayList<>();

				WebDriver driver = driverConfig.createNewBrowser();
				WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));

				Supplier<TestStatusData> verifyNotif = () -> {
					String notif = MidsUtile.getNotifications(driver, wait);
					return new TestStatusData(notif, !notif.contains("You don't have access to assign them"), "");
				};

				runStep(DismantleName.USER_LOGIN,
						() -> new TestStatusData("LOGIN", userService.userLogin(user, driver, wait), "LOGIN"),
						"User Login", "Failed to User Login", user, "", driver, process, data);

				runStep(DismantleName.TRACK, () -> new TestStatusData("NAVIGATE TO TS TRACK VIEW",
						DismantleNavigationUtile.openDismantleInfo(driver, wait, user)
								&& DismantleNavigationUtile.openReport(driver, wait, user, DismantleName.TRACK),
						""), "Navigate to Dismantle track view page", "Failed to navigate Dismantle track view page",
						user, "", driver, process, data);

				for (String planStage : planStages) {
					try {

						log.info(user + " PLAN STAGE " + planStage);

						for (String assignUser : assignUserList) {

							runStep(DismantleName.PLAN_ASSIGNMENT, () -> {
								try {

									boolean isSearched = MidsUtile.filterPlans(driver, wait,
											user.equals(Department.CIRCLE_DINC_PARTNER.getName())
													? DismantlePath.DISMANTLE_SEARCH_PATH_DINC.getPath()
													: DismantlePath.DISMANTLE_SEARCH_PATH.getPath(),
											planStage);
									driverConfig.waitForIdle(driver);

									if (!isSearched) {
										log.error("Issue in plan searching...");
										return new TestStatusData("ISSUE IN PLAN SEARCH", false, planStage);
									}

									if (MidsUtile.getReportCount(wait,
											DismantlePath.TRACK_AND_PLAN_JUN_COUNT.getPath()) <= 0) {
										log.error("PLAN NOT FOUND [" + user + " : " + assignUser + " for stage "
												+ planStage + "]");
										return new TestStatusData(" PLAN NOT FOUND", false, planStage);
									}

									String planSelectionPath = "/html/body/div[3]/app-layout-left-hybrid/div[3]/vaadin-vertical-layout/vaadin-vertical-layout/vaadin-grid/vaadin-grid-cell-content[1]";
									WebElement elm = MidsUtile.getElementInTable(driver, wait, planSelectionPath);
									elm.click();

									if (!selectDepartment(user, assignUser, driver, 2, wait)) {
										log.error("Issue in select Department Field");
										return new TestStatusData("Issue in select Department Field", false, planStage);
									}

									TestStatusData test = verifyNotif.get();
									if (!test.isStatus()) {
										test.setStage(planStage);
										return test;
									}

									try {
										Thread.sleep(2000);
									} catch (Exception e) {
										log.info(user + " : " + e.getMessage());
										e.printStackTrace();
									}

									if (!selectDepartment(user, UserDetails.getAssignName(assignUser), driver, 3,
											wait)) {
										log.error("Issue in select User Field");
										return new TestStatusData("Issue in select User Field", false, planStage);
									}

									return new TestStatusData(test.getRemark(), true, planStage);
								} catch (Exception e) {
									log.error(user + " : " + e.getMessage());
									e.printStackTrace();
									driverConfig.refreshDriver(driver);
								} finally {
									if (user.equals(Department.CIRCLE_B2B_TEAM.getName())) {
										driverConfig.refreshDriver(driver);
									}
								}
								return new TestStatusData("Issue in code...", false, planStage);
							}, "PLAN ASSIGNED", "ISSUE IN PLAN ASSIGNMENT", user, assignUser, driver, process, data);
						}

						log.info(user + " complete assignment of ");
					} catch (Exception e) {
						e.printStackTrace();
					}
				}

				userService.logOut(driver, wait);
				createResultSheet.createResultForAssignment("DISMANTLE_ASSIGNMENT_" + user, data);
				driver.close();
			});
		}

		executorService.shutdown();
		try {
			executorService.awaitTermination(30, TimeUnit.MINUTES);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

	}

	private boolean selectDepartment(String user, String assignUser, WebDriver driver, Integer idx,
			WebDriverWait wait) {
		try {
			WebElement element = MidsUtile.findShadowElement(driver,
					"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > "
							+ "vaadin-vertical-layout:nth-child(1) > vaadin-horizontal-layout:nth-child(1) > vaadin-combo-box:nth-child("
							+ idx + ")",
					XPathConstant.INPUT, idx == 2 ? XPathConstant.SELECT_DEPARTMENT : XPathConstant.SELECT_USER);
			JavascriptExecutor js = (JavascriptExecutor) driver;
			js.executeScript("arguments[0].value='';"
					+ "arguments[0].dispatchEvent(new CustomEvent('value-changed', {detail:{value:''}, bubbles:true}));",
					element);
			element.sendKeys(
					assignUser.equals(Department.CIRCLE_DINC_PARTNER.getName()) ? "Circle I&C Partner" : assignUser);
			Thread.sleep(300);
			element.sendKeys(Keys.ENTER);
			driverConfig.waitForIdle(driver);
			boolean b = false;

			for (int i = 0; i < 5; i++) {
				try {
					WebElement confirmElm = MidsUtile.findShadowElement(driver,
							"body > vaadin-dialog-overlay:nth-child(7)",
							"vaadin-button[role='button'][theme='primary']", XPathConstant.BUTTON);

					confirmElm.click();
					driverConfig.waitForIdle(driver);
					b = true;
					break;
				} catch (Exception e) {
					log.info(user + " : retry.." + i);
					Thread.sleep(300);
				}
			}
			if (!b)
				return false;
		} catch (Exception e) {
			e.printStackTrace();
			log.info(user + " : " + e.getMessage());
			return false;
		}
		return true;
	}

	private void runStep(DismantleName name, Supplier<TestStatusData> step, String successMsg, String errorMsg,
			String department, String assignedDep, WebDriver driver, ProcessCalculationUtile process,
			List<ProcessData> data) {

		process.start(name.name());
		TestStatusData result = step.get();
		driverConfig.waitForIdle(driver);
		process.end(name.name());

		String time = process.getExecutionTime(name.name());

		data.add(createResultSheet.createResultData(name.name(), time, result.isStatus() ? successMsg : errorMsg,
				result.isStatus(), department, assignedDep, result.getRemark() != null ? result.getRemark() : "",
				result.getStage()));

		log.info(department + " --> " + assignedDep + " [" + result.getStage() + "]" + " : " + result.isStatus() + " ["
				+ time + "]");
	}

}
