package dev.snk.quality.page;

import dev.snk.quality.component.AppHeader;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class InventoryPage extends BasePage {
    private static final By TITLE = By.className("title");

    public InventoryPage(WebDriver driver) {
        super(driver);
    }

    @Step("Read inventory page title")
    public String title() {
        return text(TITLE);
    }

    public AppHeader header() {
        return new AppHeader(driver);
    }
}
