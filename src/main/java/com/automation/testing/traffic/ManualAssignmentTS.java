package com.automation.testing.traffic;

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
import com.automation.testing.enums.TrafficServiceName;
import com.automation.testing.enums.TrafficShiftingPath;
import com.automation.testing.interfaces.XPathConstant;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.UserService;
import com.automation.testing.sourcecredentials.UserDetails;
import com.automation.testing.utile.MidsUtile;
import com.automation.testing.utile.ProcessCalculationUtile;
import com.automation.testing.utile.TsNavigateUtile;

@Component
public class ManualAssignmentTS {

	private static final Logger log = LoggerFactory.getLogger(ManualAssignmentTS.class);

	private final UserService userService;
	private final CreateResultSheet createResultSheet;
	private final ExecutorService executorService;
	private final DriverConfig driverConfig;

	public ManualAssignmentTS(UserService userService, DriverConfig driverConfig, CreateResultSheet createResultSheet,
			ExecutorService executorService) {
		this.userService = userService;
		this.createResultSheet = createResultSheet;
		this.executorService = executorService;
		this.driverConfig = driverConfig;
	}

	private List<String> planStages = List.of("Cancelled", "CSR Confirmation Pending", "FTTH Confirmation Pending",
			"LB Upgrade Pending", "New HOP Deployment Pending", "On HOLD (Access Issue)", "On HOLD (Descope)",
			"On HOLD (Field Issue)", "On HOLD (Material Required)", "On HOLD (Media issue)", "On HOLD (POP Not RFS)",
			"On HOLD (Revise Plan)", "RA Provisioning Pending", "Traffic Shifting Completed",
			"Traffic Shifting Pending", "TS Plan Release Pending");

	private Map<String, List<String>> userAllocationList = new LinkedHashMap<>() {
		/**
		 * 
		 */
		private static final long serialVersionUID = 1L;

		{
			put(Department.CIRCLE_MW_PLANNER.getName(), List.of(Department.CIRCLE_MW_PLANNER.getName(),
					Department.CIRCLE_DEPLOYMENT_TEAM.getName(), Department.CIRCLE_OPERATION_TEAM.getName()));

			put(Department.CIRCLE_DEPLOYMENT_TEAM.getName(), List.of(Department.CIRCLE_DEPLOYMENT_TEAM.getName()));

			put(Department.CIRCLE_OPERATION_TEAM.getName(), List.of(Department.CIRCLE_OPERATION_TEAM.getName()));

			put(Department.CIRCLE_FTTH_TEAM.getName(), List.of(Department.CIRCLE_FTTH_TEAM.getName()));

			put(Department.CIRCLE_NOC_TEAM.getName(), List.of(Department.CIRCLE_NOC_TEAM.getName()));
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
					return new TestStatusData(notif,
							!notif.contains("don't meet the required conditions for assignment"), "");
				};

				runStep(TrafficServiceName.USER_LOGIN,
						() -> new TestStatusData("LOGIN", userService.userLogin(user, driver, wait), "LOGIN"),
						"User Login", "Failed to User Login", user, "", driver, process, data);

				runStep(TrafficServiceName.NAVIGATE_TS_TARCK_VIEW, () -> new TestStatusData("NAVIGATE TO TS TRACK VIEW",
						TsNavigateUtile.navigateToTsPage(driver, wait, user) && TsNavigateUtile.navigateToReport(driver,
								wait, user, TrafficShiftingPath.TRAFFIC_TRACK_VIEW.getPath()),
						""), "Navigate to TS track view page", "Failed to navigate TS track view page", user, "",
						driver, process, data);
				for (String assignUser : assignUserList) {
					try {

						log.info(user + " Start to assin plan to " + assignUser);

						for (String planStage : planStages) {

							runStep(TrafficServiceName.PLAN_ASSIGNMENT, () -> {
								try {
									MidsUtile.filterPlans(driver, wait,
											TrafficShiftingPath.SEARCH_BY_PLAN_STAGE.getPath(), planStage);
									driverConfig.waitForIdle(driver);

									if (MidsUtile.getReportCount(wait,
											TrafficShiftingPath.TRAFIC_TRACK_VIEW_COUNT_PATH.getPath()) <= 0) {
										log.info("PLAN NOT FOUND [" + user + " : " + assignUser + " for stage "
												+ planStage + "]S");
										return new TestStatusData(" PLAN NOT FOUND", false, planStage);
									}

									String planSelectionPath = "/html/body/div[3]/app-layout-left-hybrid/div[3]/vaadin-vertical-layout/vaadin-vertical-layout/vaadin-grid/vaadin-grid-cell-content[1]";
									WebElement elm = MidsUtile.getElementInTable(driver, wait, planSelectionPath);
									elm.click();

									if (!selectDepartment(user, assignUser,
											"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > "
													+ "vaadin-vertical-layout:nth-child(1) > vaadin-horizontal-layout:nth-child(1) > "
													+ "vaadin-combo-box:nth-child(2)",
											"input[placeholder='Select Department']", driver)) {
										log.info("Issue in select Department Field");
										return new TestStatusData("Issue in select Department Field", false, planStage);
									}

									TestStatusData test = verifyNotif.get();
									if (!test.isStatus()) {
										test.setStage(planStage);
										return test;
									}

									WebElement closeBtn = driver
											.findElement(By.xpath("//vaadin-button[normalize-space()='✖']"));

									((JavascriptExecutor) driver).executeScript("arguments[0].click();", closeBtn);

									try {
										Thread.sleep(2000);
									} catch (Exception e) {
										log.info(user + " : " + e.getMessage());
										e.printStackTrace();
									}

									if (!selectDepartment(user, UserDetails.getAssignName(assignUser),
											"vaadin-combo-box[label='Select User']", "input[placeholder='Select User']",
											driver)) {
										log.info("Issue in select User Field");
										return new TestStatusData("Issue in select User Field", false, planStage);
									}

									test = verifyNotif.get();
									if (!test.isStatus()) {
										test.setStage(planStage);
										return test;
									}
									return new TestStatusData(test.getRemark(), true, planStage);
								} catch (Exception e) {
									log.info(user + " : " + e.getMessage());
									e.printStackTrace();
								} finally {
									driverConfig.refreshDriver(driver);
								}
								return new TestStatusData("Issue in code...", false, planStage);
							}, "PLAN ASSIGNED", "ISSUE IN PLAN ASSIGNMENT", user, assignUser, driver, process, data);
						}

						log.info(user + " complete assignment of " + assignUser);
					} catch (Exception e) {
						e.printStackTrace();
					}
				}
				userService.logOut(driver, wait);
				createResultSheet.createResultForAssignment("TS_ASSIGNMENT_" + user, data);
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

	private boolean selectDepartment(String user, String assignDep, String path, String placeholder, WebDriver driver) {
		try {
			WebElement element = MidsUtile.findShadowElement(driver, path, XPathConstant.INPUT, placeholder);
			Thread.sleep(300);
			element.sendKeys(assignDep);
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

	private void runStep(TrafficServiceName name, Supplier<TestStatusData> step, String successMsg, String errorMsg,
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
