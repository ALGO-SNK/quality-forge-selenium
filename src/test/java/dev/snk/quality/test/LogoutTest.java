package dev.snk.quality.test;

import dev.snk.quality.listener.ConfigurableRetry;
import dev.snk.quality.page.LoginPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("SauceDemo web experience")
@Feature("Session management")
public final class LogoutTest extends BaseUiTest {
    @Test(groups = {"smoke", "regression"}, retryAnalyzer = ConfigurableRetry.class)
    @Severity(SeverityLevel.CRITICAL)
    public void authenticatedUserCanLogout() {
        LoginPage returnedLogin = loginPage.loginAs("standard_user", "secret_sauce").header().logout();
        assertThat(returnedLogin.isDisplayed()).isTrue();
    }
}
