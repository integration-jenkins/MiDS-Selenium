package com.automation.testing.testcase;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.automation.testing.config.DriverConfig;
import com.automation.testing.data.ProcessData;
import com.automation.testing.enums.Department;
import com.automation.testing.enums.DprPlanTrackPath;
import com.automation.testing.enums.ProcessName;
import com.automation.testing.service.CreateResultSheet;
import com.automation.testing.service.DprPlanCompletionService;
import com.automation.testing.service.UserService;
import com.automation.testing.utile.DprPlanCompletionUtile;
import com.automation.testing.utile.MidsUtile;
import com.automation.testing.utile.ProcessCalculationUtile;

@Component
public class PriTest {

	private static final Logger log = LoggerFactory.getLogger(DprPlanCompletionTest.class);

	private final UserService userService;
	private final WebDriverWait wait;
	private final WebDriver driver;
	private final DprPlanCompletionService dprPlanCompletionService;
	private final CreateResultSheet createResultSheet;

	public PriTest(UserService userService, WebDriverWait wait, DriverConfig driverConfig, WebDriver driver,
			DprPlanCompletionService dprPlanCompletionService, CreateResultSheet createResultSheet) {
		this.userService = userService;
		this.wait = wait;
		this.driver = driver;
		this.dprPlanCompletionService = dprPlanCompletionService;
		this.createResultSheet = createResultSheet;
	}

	private ProcessCalculationUtile process = new ProcessCalculationUtile();
	private List<ProcessData> data = new ArrayList<>();

	private final String USER = Department.CIRCLE_DEPLOYMENT_TEAM.getName();
	private String linkId = "CNGT11-BMGR11";

	private List<String> positiveTestList = List.of("Site A RFAI Survey Date - Site A RFAI filled",
			"Site B RFAI Survey Date - Site B RFAI filled", "Site A & Site B RFAI Survey Date - Both RFAI dates filled",
			"Site-wise PRI dependency - Site A RFAI filled, Site B RFAI blank",
			"Site-wise PRI dependency - Site B RFAI filled, Site A RFAI blank",
			"PRI Open Date - Open date equal to RFAI date", "PRI Open Date - Open date after RFAI",
			"PRI Open Date - Same site, previous PRI closed", "PRI Category - Different category, same site",
			"PRI Category - Different category date equal to existing open date",
			"PRI Category - Different category after existing open date", "PRI Category - Maximum category selection",
			"PRI Category - Single category", "PRI Remarks - Random remarks",
			"PRI Date - Single open date for two categories", "PRI Date - Single closed date for two categories",
			"I&C Date - All previous PRIs closed", "I&C Date - New PRI after I&C date",
			"I&C Date - I&C date equal to last PRI closed date");

	public void run() {

		runStep(ProcessName.USER_LOGIN, () -> userService.userLogin(USER), "User Login", "Failed to login", null);

		runStep(ProcessName.OPEN_DPR_PLAN, () -> {
			return dprPlanCompletionService.searchDprPlanByLinkId(linkId)
					&& MidsUtile.clickElement(wait, DprPlanTrackPath.SR_RAFI_TAB.getPath());
		}, linkId + " plan found", linkId + " not found", null);

		runStep(ProcessName.FILL_RFAI_DATE, () -> fillRfaiDates(), "Verify Pri", "Issue to verify Pri", null);

		runStep(ProcessName.VERIFY_PRI, () -> verifypri(linkId.split("-")[0]), "Verified Pri", "Issue to verify Pri",
				positiveTestList);

		createResultSheet.createResultBulkUpload(USER, data);
	}

	private boolean fillRfaiDates() {
		try {
			WebElement elm1 = MidsUtile.findShadowElement(driver,
					"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-form-layout:nth-child(3) > vaadin-date-picker:nth-child(16)",
					"#input", "input[part='value']");

			elm1.sendKeys(DprPlanCompletionUtile.getDate());
			elm1.sendKeys(Keys.ENTER);

			WebElement elm2 = MidsUtile.findShadowElement(driver,
					"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-form-layout:nth-child(3) > vaadin-date-picker:nth-child(28)",
					"#input", "input[part='value']");

			elm2.sendKeys(DprPlanCompletionUtile.getDate());
			elm2.sendKeys(Keys.ENTER);
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return false;
		}

		return true;
	}

	private boolean verifypri(String id) {
		boolean b = true;
		try {

			b &= MidsUtile.clickElement(wait,
					"/html/body/div[3]/app-layout-left-hybrid/div[3]/vaadin-vertical-layout/vaadin-form-layout/vaadin-button");

			try {
				Thread.sleep(3000);
			} catch (Exception e) {
				// TODO: handle exception
				e.printStackTrace();
			}

			int[] idxArr = new int[] { 4, 6, 7, 8, 11 };
			for (int i = 0; i < idxArr.length; i++) {
				if (idxArr[i] == 4 || idxArr[i] == 6) {
					WebElement element = idxArr[i] == 4
							? MidsUtile.findShadowElement(driver, "#issueCategory1", "#input", "#inputField",
									"input[part='value']")
							: MidsUtile.findShadowElement(driver,
									"vaadin-combo-box[class='planEditText'][theme='errorComboMidsDpr']", "#input",
									"input[role='combobox']");
					// Scroll into view
					((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});",
							element);

					// Wait until interactable, then enter the value
					wait.until(ExpectedConditions.elementToBeClickable(element));

					element.click();
					element.sendKeys(idxArr[i] == 4 ? "Access" : id);
					element.sendKeys(Keys.ENTER);
				} else if (idxArr[i] == 7 || idxArr[i] == 11) {
					WebElement element = idxArr[i] == 7 ? MidsUtile.findShadowElement(driver,
							"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-form-layout:nth-child(3) > vaadin-form-layout:nth-child(48) > vaadin-text-field:nth-child("
									+ idxArr[i] + ")",
							"input[part='value']")
							: MidsUtile.findShadowElement(driver,
									"vaadin-text-field[class='planEditText'][theme='errorComboMidsDpr']",
									"input[part='value']");
					((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});",
							element);

					wait.until(ExpectedConditions.elementToBeClickable(element));

					element.click();
					element.sendKeys("pri");
					element.sendKeys(Keys.ENTER);
				} else {
					WebElement element = MidsUtile.findShadowElement(driver,
							"vaadin-date-picker[class='planEditText'][theme='my-error']", "#input",
							"input[part='value']");

					// Scroll into view
					((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});",
							element);

					// Wait until interactable, then enter the value
					wait.until(ExpectedConditions.elementToBeClickable(element));

					element.click();
					element.sendKeys(DprPlanCompletionUtile.getDate());
					element.sendKeys(Keys.ENTER);
				}
			}

			dprPlanCompletionService.saveButton();

			WebElement elms = MidsUtile.getElement(wait,
					"/html/body/div[3]/app-layout-left-hybrid/div[3]/vaadin-vertical-layout/vaadin-form-layout/vaadin-form-layout/vaadin-horizontal-layout[1]/label[2]");
			String priId = elms.getText();
			log.info("Pri Id = " + priId);

			dprPlanCompletionService.backButton();
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return false;
		}
		return b;
	}

	private void runStep(ProcessName name, Supplier<Boolean> step, String successMsg, String errorMsg,
			List<String> validationList) {

		process.start(name.name());
		boolean result = step.get(); // run the actual process
		process.end(name.name());

		String time = process.getExecutionTime(name.name());

		if (result && validationList == null) {
			data.add(createResultSheet.createResultData(name.name(), time, true, successMsg, USER));
			log.info(name.name() + " -> " + time + " execute");
		} else {
			if (validationList != null && !validationList.isEmpty()) {
				// multiple error rows
				for (String err : validationList) {
					String attributeName = err.split("-")[0];
					String attributeRemark = err.split("-")[1];
					data.add(createResultSheet.createResultData(name.name(), time, true, "Pri Validation", USER,
							attributeName, attributeRemark));
				}
			} else {
				// single generic error
				data.add(createResultSheet.createResultData(name.name(), time, false, errorMsg, USER));
			}
			log.info(name.name() + " -> " + time + " FAILED");
		}

	}

}
