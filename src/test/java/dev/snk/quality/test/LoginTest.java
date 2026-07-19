package dev.snk.quality.test;

import dev.snk.quality.data.JsonData;
import dev.snk.quality.data.LoginCase;
import dev.snk.quality.listener.ConfigurableRetry;
import dev.snk.quality.page.InventoryPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.TmsLink;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("SauceDemo web experience")
@Feature("Authentication")
public final class LoginTest extends BaseUiTest {
    private static final List<LoginCase> CASES = JsonData.read("/testdata/login-cases.json", LoginCase[].class);

    @DataProvider(name = "validLogins", parallel = true)
    public Object[][] validLogins() {
        return JsonData.dataProvider(CASES, LoginCase::valid);
    }

    @DataProvider(name = "invalidLogins", parallel = true)
    public Object[][] invalidLogins() {
        return JsonData.dataProvider(CASES, testCase -> !testCase.valid());
    }

    @Test(dataProvider = "validLogins", groups = {"smoke", "regression"}, retryAnalyzer = ConfigurableRetry.class)
    @Severity(SeverityLevel.BLOCKER)
    @TmsLink("LOGIN-001")
    public void validUserCanLogin(LoginCase testCase) {
        InventoryPage inventory = loginPage.loginAs(testCase.username(), testCase.password());
        assertThat(inventory.title()).as(testCase.description()).isEqualTo(testCase.expectedTitle());
    }

    @Test(dataProvider = "invalidLogins", groups = {"validation", "regression"}, retryAnalyzer = ConfigurableRetry.class)
    @Severity(SeverityLevel.CRITICAL)
    public void invalidCredentialsShowExpectedMessage(LoginCase testCase) {
        loginPage.loginAs(testCase.username(), testCase.password());
        assertThat(loginPage.errorMessage()).as(testCase.description()).isEqualTo(testCase.expectedError());
    }
}
