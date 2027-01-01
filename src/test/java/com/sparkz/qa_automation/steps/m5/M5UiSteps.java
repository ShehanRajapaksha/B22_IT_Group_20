package com.sparkz.qa_automation.steps.m5;

import com.sparkz.qa_automation.config.DriverManager;
import com.sparkz.qa_automation.config.TestConfig;
import com.sparkz.qa_automation.context.TestContext;
import com.sparkz.qa_automation.pages.client.ClientCatalogPage;
import com.sparkz.qa_automation.pages.client.ClientHeaderComponent;
import com.sparkz.qa_automation.pages.client.ClientLoginPage;
import com.sparkz.qa_automation.pages.client.ClientRegistrationPage;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Step definitions for Member 05 Client registration UI scenarios.
 */
public class M5UiSteps {

    @Autowired
    private TestContext context;

    private WebDriver driver() {
        return DriverManager.getDriver();
    }

    /** Waits for content the page renders after an API call (header session check, plant list). */
    private void waitUntil(BooleanSupplier condition, String description) {
        new WebDriverWait(driver(), Duration.ofSeconds(TestConfig.getTimeoutSeconds()))
                .withMessage(description)
                .until(d -> condition.getAsBoolean());
    }

    @Given("the Guest opens the Client registration page")
    public void guestOpensRegistrationPage() {
        driver().manage().deleteAllCookies();
        new ClientRegistrationPage(driver()).open();
    }

    @Given("the Client is logged in with the default credentials")
    public void clientIsLoggedInWithDefaultCredentials() {
        ClientLoginPage loginPage = new ClientLoginPage(driver()).open();
        loginPage.login(TestConfig.getClientUsername(), TestConfig.getClientPassword());
        loginPage.waitForUrlNotContains(ClientLoginPage.PATH);
    }

    @Given("the Guest opens registration with the unsafe return address")
    public void guestOpensRegistrationWithUnsafeReturnAddress() {
        driver().manage().deleteAllCookies();
        new ClientRegistrationPage(driver()).openPath(
                ClientRegistrationPage.PATH + "?returnTo=/client/../admin");
    }

    @When("the Guest opens the Client path {string}")
    public void guestOpensClientPath(String path) {
        new ClientCatalogPage(driver()).openPath(path);
    }

    @When("the Guest submits the registration form with all fields empty")
    public void guestSubmitsEmptyRegistrationForm() {
        new ClientRegistrationPage(driver()).submit();
    }

    @When("the Guest submits registration details with username {string}, email {string}, password {string}, and confirmation {string}")
    public void guestSubmitsRegistrationDetails(String username, String email, String password,
                                                String confirmPassword) {
        new ClientRegistrationPage(driver()).enterDetails(
                "Nimal Perera", email, username, password, confirmPassword);
        new ClientRegistrationPage(driver()).submit();
    }

    @When("the Guest submits registration details using unique account data")
    public void guestSubmitsUniqueRegistrationDetails() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        context.setRegistrationUsername("m5ui_" + suffix);
        context.setRegistrationEmail("m5ui_" + suffix + "@test.com");
        context.setRegistrationPassword("Secret@123");
        ClientRegistrationPage page = new ClientRegistrationPage(driver());
        page.enterDetails("Nimal Perera", context.getRegistrationEmail(),
                context.getRegistrationUsername(), context.getRegistrationPassword(),
                context.getRegistrationPassword());
        page.submit();
    }

    @When("the Client logs in on the current registration redirect")
    public void clientLogsInOnCurrentRegistrationRedirect() {
        ClientLoginPage page = new ClientLoginPage(driver());
        page.login(context.getRegistrationUsername(), context.getRegistrationPassword());
        page.waitForUrlNotContains(ClientLoginPage.PATH);
    }

    @Then("the Client header should show the Guest links only")
    public void clientHeaderShouldShowGuestLinksOnly() {
        ClientHeaderComponent header = new ClientHeaderComponent(driver());
        assertTrue(header.isLoginLinkDisplayed(), "Guest header should show Login");
        assertTrue(header.isRegisterLinkDisplayed(), "Guest header should show Register");
        assertFalse(header.isMyPurchasesLinkDisplayed(), "Guest header should not show My Purchases");
        assertFalse(header.isLogoutDisplayed(), "Guest header should not show Logout");
    }

    @Then("the Client header should show username {string}, My Purchases, and Logout")
    public void clientHeaderShouldShowClientLinks(String username) {
        ClientHeaderComponent header = new ClientHeaderComponent(driver());
        waitUntil(() -> header.isUsernameDisplayed(username), "Client username should be visible");
        assertTrue(header.isMyPurchasesLinkDisplayed(), "Client header should show My Purchases");
        assertTrue(header.isLogoutDisplayed(), "Client header should show Logout");
    }

    @Then("the registration form should contain all five fields")
    public void registrationFormShouldContainFiveFields() {
        assertTrue(new ClientRegistrationPage(driver()).isRegistrationFormDisplayed(),
                "Registration page should show Full Name, Email, Username, Password and Confirm Password");
    }

    @Then("the registration page should show these messages:")
    public void registrationPageShouldShowMessages(io.cucumber.datatable.DataTable messages) {
        ClientRegistrationPage page = new ClientRegistrationPage(driver());
        for (String message : messages.asList()) {
            String text = page.waitForText(message);
            assertTrue(text.contains(message), "Expected registration message '" + message + "' in: " + text);
        }
    }

    @Then("the registration page should show only one occurrence of {string}")
    public void registrationPageShouldShowOneOccurrence(String message) {
        String text = new ClientRegistrationPage(driver()).waitForText(message);
        assertEquals(1, text.split(java.util.regex.Pattern.quote(message), -1).length - 1,
                "Expected exactly one occurrence of the first validation message");
    }

    @Then("the registration should redirect to the Client login page with the success message")
    public void registrationShouldRedirectToLoginWithSuccessMessage() {
        ClientRegistrationPage page = new ClientRegistrationPage(driver());
        page.waitForUrlContains(ClientLoginPage.PATH);
        assertTrue(page.getCurrentPath().startsWith(ClientLoginPage.PATH),
                "Expected Client login page, found " + page.getCurrentUrl());
        assertTrue(new ClientLoginPage(driver()).getAlertOrBodyText()
                        .contains("Registration successful. Please log in."),
                "Registration success message was not displayed");
    }

    @And("the registered Client can log in with the new account")
    public void registeredClientCanLogInWithNewAccount() {
        ClientLoginPage page = new ClientLoginPage(driver()).open();
        page.login(context.getRegistrationUsername(), context.getRegistrationPassword());
        page.waitForUrlNotContains(ClientLoginPage.PATH);
        assertFalse(page.getCurrentPath().startsWith(ClientLoginPage.PATH),
                "Newly registered Client should be able to log in");
    }

    @Then("the logged-in Client should be redirected to the Plant Catalog")
    public void loggedInClientShouldBeRedirectedToCatalog() {
        ClientCatalogPage catalogPage = new ClientCatalogPage(driver());
        catalogPage.waitForUrlContains(ClientCatalogPage.CATALOG_PATH);
        assertEquals(ClientCatalogPage.CATALOG_PATH, catalogPage.getCurrentPath());
        waitUntil(catalogPage::isCatalogLoaded, "Plant Catalog should be displayed");
    }
}
