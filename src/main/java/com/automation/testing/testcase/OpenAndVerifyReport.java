package com.automation.testing.testcase;

import java.util.Arrays;
import java.util.List;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.stereotype.Component;

import com.automation.testing.config.DriverConfig;
import com.automation.testing.enums.Department;
import com.automation.testing.service.DprPlanCompletionService;
import com.automation.testing.service.UserService;

@Component
public class OpenAndVerifyReport {

	private final UserService userService;
	private final WebDriverWait wait;
	private final WebDriver driver;
	private final DprPlanCompletionService dprPlanCompletionService;

	public OpenAndVerifyReport(UserService userService, WebDriverWait wait, DriverConfig driverConfig, WebDriver driver,
			DprPlanCompletionService dprPlanCompletionService) {
		this.userService = userService;
		this.wait = wait;
		this.driver = driver;
		this.dprPlanCompletionService = dprPlanCompletionService;
	}

	public void run() {

		try {

			userService.userLogin(Department.CIRCLE_MW_PLANNER.getName());

			List<String> planId = Arrays.asList("MW-N-MP-12032024-9647", "MW-N-ASM-21052024-7133",
					"MW-N-ASM-21052024-7140", "MW-N-ASM-21052024-7135", "MW-N-NE-21052024-7142",
					"MW-N-NE-21052024-7143", "MW-N-NE-21052024-7144", "MW-N-NE-21052024-7148", "MW-N-MP-24072024-15562",
					"MW-N-MP-24072024-15603", "MW-N-PB-03092024-633", "MW-N-PB-05092024-1292", "MW-N-MP-31082024-26530",
					"MW-N-PB-02092024-46", "MW-N-PB-02092024-47", "MW-N-PB-02092024-48", "MW-N-PB-02092024-49",
					"MW-N-PB-02092024-52", "MW-N-PB-02092024-56", "MW-N-PB-02092024-59", "MW-N-PB-02092024-65",
					"MW-N-PB-02092024-67", "MW-N-PB-02092024-86", "MW-N-PB-20092024-5330", "MW-N-PB-04092024-857",
					"MW-N-PB-04102024-9190", "MW-N-PB-21092024-5452", "MW-N-MP-07102024-9863", "MW-N-MP-29012025-11337",
					"MW-N-MP-29012025-11432", "MW-N-ROTN-24012025-10259", "MW-N-ROTN-04032025-2823",
					"MW-N-RAJ-14022025-3603", "MW-N-ROTN-24032025-7692", "MW-N-PB-02092024-85", "MW-N-NE-21052024-7145",
					"MW-N-MP-27032025-8710");

			Integer count = 1;
			Integer size = planId.size();
			for (String id : planId) {
				try {
					// verify plan
					System.out.println(id + " verification");
					dprPlanCompletionService.searchDprPlanByPlanId(id);

					dprPlanCompletionService.saveButton();

					dprPlanCompletionService.backButton();

					System.out.println("Total count = " + count + "/" + size);

					count++;
				} catch (Exception e) {
					// TODO: handle exception
					e.printStackTrace();
					System.out.print(id + " Failed");
				}
			}

			userService.logOut(driver, wait);

		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}

	}

}
