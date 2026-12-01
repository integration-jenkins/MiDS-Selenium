package com.automation.testing.dismantle;

import java.util.function.Supplier;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.automation.testing.config.DriverConfig;
import com.automation.testing.data.TestStatusData;
import com.automation.testing.data.WebElementContex;
import com.automation.testing.enums.Department;
import com.automation.testing.enums.DismantlePath;
import com.automation.testing.interfaces.XPathConstant;
import com.automation.testing.sourcecredentials.UserDetails;
import com.automation.testing.utile.MidsUtile;
import com.google.common.base.Function;

public class DismantleUtile {

	private static final Logger log = LoggerFactory.getLogger(DismantleUtile.class);

	public static boolean doAbleStatus(WebElementContex contex) {

		boolean b = true;
		try {
			// fill do-able status
			WebElement element = MidsUtile.findShadowElement(contex.getDriver(),
					"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-vertical-layout:nth-child(1) > vaadin-vertical-layout:nth-child(2) > vaadin-form-layout:nth-child(2) > vaadin-combo-box:nth-child(13)",
					XPathConstant.INPUT, "input[placeholder='Do-able input']");
			element.clear();
			Thread.sleep(300);
			element.sendKeys("Do-able");
			Thread.sleep(300);
			element.sendKeys(Keys.ENTER);

			contex.getDriverConfig().waitForIdle(contex.getDriver());
			Thread.sleep(500);

			// Fill Yes
			b &= MidsUtile.clickElement(contex.getWait(),
					"//*[@id=\"overlay\"]/flow-component-renderer/div/vaadin-vertical-layout/vaadin-radio-group/vaadin-radio-button[1]");

			// confirm
			b &= MidsUtile.clickElement(contex.getWait(),
					"//*[@id=\"overlay\"]/flow-component-renderer/div/vaadin-vertical-layout/vaadin-horizontal-layout/vaadin-button[2]");

		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}

		return b;
	}

	public static boolean addSiteDetails(WebElementContex contex, String site) {
		boolean b = true;
		try {
			log.info("Fills Ts Site data");

			WebElement element = MidsUtile.findShadowElement(contex.getDriver(),
					"body > vaadin-dialog-overlay:nth-child(7) > flow-component-renderer:nth-child(1) > div:nth-child(1) > vaadin-vertical-layout:nth-child(1) > vaadin-horizontal-layout:nth-child(3) > vaadin-button:nth-child(1)",
					"#button");
			MidsUtile.clickElement(element);

			Thread.sleep(1000);

			WebElement elm = MidsUtile.findShadowElement(contex.getDriver(),
					"body > vaadin-dialog-overlay:nth-child(6) > flow-component-renderer:nth-child(1) > div:nth-child(1) > vaadin-vertical-layout:nth-child(1) > vaadin-vertical-layout:nth-child(2) > vaadin-vertical-layout:nth-child(1) > vaadin-horizontal-layout:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-combo-box:nth-child(1)",
					XPathConstant.INPUT, XPathConstant.COMBOX);
			Thread.sleep(300);
			elm.sendKeys(site);
			elm.sendKeys(Keys.ENTER);

			MidsUtile.clickElement(contex.getWait(),
					"//*[@id=\"overlay\"]/flow-component-renderer/div/vaadin-vertical-layout/vaadin-vertical-layout/vaadin-vertical-layout/vaadin-horizontal-layout/vaadin-vertical-layout[2]/vaadin-horizontal-layout/vaadin-checkbox[3]");

			MidsUtile.clickElement(contex.getWait(),
					"//*[@id=\"overlay\"]/flow-component-renderer/div/vaadin-vertical-layout/vaadin-horizontal-layout[2]/vaadin-button[2]");

			log.info("Ts Site Data is filed");

		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			log.error("Failed to fill Ts details");
			return false;
		}
		return b;
	}

	public static boolean assignPlanToUser(WebElementContex contex, String dep, String linkId) {

		try {

			boolean isSearched = MidsUtile.filterPlans(contex.getDriver(), contex.getWait(),
					DismantlePath.DISMANTLE_SEARCH_BY_LINK_ID.getPath(), linkId);
			contex.getDriverConfig().waitForIdle(contex.getDriver());

			if (!isSearched) {
				log.error("Issue in plan searching...");
				return false;
			}

			if (MidsUtile.getReportCount(contex.getWait(), DismantlePath.TRACK_AND_PLAN_JUN_COUNT.getPath()) <= 0) {
				log.error("PLAN NOT FOUND for Id {} for to user {}", linkId, dep);
				return false;
			}

			String planSelectionPath = "/html/body/div[3]/app-layout-left-hybrid/div[3]/vaadin-vertical-layout/vaadin-vertical-layout/vaadin-grid/vaadin-grid-cell-content[1]";
			WebElement elm = MidsUtile.getElementInTable(contex.getDriver(), contex.getWait(), planSelectionPath);
			elm.click();

			if (!selectDepartment(dep, UserDetails.getAssignDepartment(dep), 2, contex)) {
				log.error("Issue in select Department Field");
				return false;
			}

			try {
				Thread.sleep(2000);
			} catch (Exception e) {
				log.error("{} : {}", dep, e.getMessage());
				e.printStackTrace();
			}

			if (!selectDepartment(dep, UserDetails.getAssignName(dep), 3, contex)) {
				log.error("Issue in select User Field");
				return false;
			}

			log.info("{} plan assin to {}", linkId, dep);
			contex.getDriverConfig().waitForIdle(contex.getDriver());

		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return false;
		}

		return true;

	}

	private static boolean selectDepartment(String user, String assignUser, Integer idx, WebElementContex contex) {
		try {
			WebElement element = MidsUtile.findShadowElement(contex.getDriver(),
					"body > div:nth-child(4) > app-layout-left-hybrid:nth-child(1) > div:nth-child(3) > vaadin-vertical-layout:nth-child(1) > vaadin-vertical-layout:nth-child(1) > vaadin-horizontal-layout:nth-child(1) > vaadin-combo-box:nth-child("
							+ idx + ")",
					XPathConstant.INPUT, idx == 2 ? XPathConstant.SELECT_DEPARTMENT : XPathConstant.SELECT_USER);
			JavascriptExecutor js = (JavascriptExecutor) contex.getDriver();
			js.executeScript("arguments[0].value='';"
					+ "arguments[0].dispatchEvent(new CustomEvent('value-changed', {detail:{value:''}, bubbles:true}));",
					element);
			element.sendKeys(
					assignUser.equals(Department.CIRCLE_DINC_PARTNER.getName()) ? "Circle I&C Partner" : assignUser);
			Thread.sleep(300);
			element.sendKeys(Keys.ENTER);
			contex.getDriverConfig().waitForIdle(contex.getDriver());
			boolean b = false;

			for (int i = 0; i < 5; i++) {
				try {
					WebElement confirmElm = MidsUtile.findShadowElement(contex.getDriver(),
							"body > vaadin-dialog-overlay:nth-child(7)",
							"vaadin-button[role='button'][theme='primary']", XPathConstant.BUTTON);

					confirmElm.click();
					contex.getDriverConfig().waitForIdle(contex.getDriver());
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

}