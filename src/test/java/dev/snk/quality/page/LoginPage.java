package dev.snk.quality.page;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import static dev.snk.quality.config.FrameworkSettings.settings;

public final class LoginPage extends BasePage {
    private static final By USERNAME = By.id("user-name");
    private static final By PASSWORD = By.id("password");
    private static final By LOGIN = By.id("login-button");
    private static final By ERROR = By.cssSelector(".error-message-container h3");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    @Step("Open the SauceDemo login page")
    public LoginPage open() {
        driver.get(settings().baseUrl().toString());
        visible(USERNAME);
        return this;
    }

    @Step("Sign in as {username}")
    public InventoryPage loginAs(String username, String password) {
        type(USERNAME, username);
        type(PASSWORD, password);
        click(LOGIN);
        return new InventoryPage(driver);
    }

    @Step("Read login validation message")
    public String errorMessage() {
        return text(ERROR);
    }

    public boolean isDisplayed() {
        return visible(LOGIN).isDisplayed();
    }
}
