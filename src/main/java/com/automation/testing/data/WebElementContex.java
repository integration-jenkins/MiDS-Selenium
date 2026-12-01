package com.automation.testing.data;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.stereotype.Component;

import com.automation.testing.config.DriverConfig;

public class WebElementContex {

	private final WebDriver driver;
	private final WebDriverWait wait;
	private final DriverConfig driverConfig;

	public WebElementContex(WebDriver driver, WebDriverWait wait, DriverConfig driverConfig) {
		this.driver = driver;
		this.wait = wait;
		this.driverConfig = driverConfig;
	}

	public WebDriver getDriver() {
		return driver;
	}

	public WebDriverWait getWait() {
		return wait;
	}

	public DriverConfig getDriverConfig() {
		return driverConfig;
	}

}
