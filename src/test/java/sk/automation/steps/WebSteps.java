package sk.automation.steps;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Selenide;
import io.cucumber.java.en.*;
import org.openqa.selenium.By;
import sk.automation.utils.ConfigLoader;
import sk.automation.utils.StepContext;

import static com.codeborne.selenide.Selenide.*;

public class WebSteps {
    private int currentStepIndex = 1;

    @Given("open {string}")
    public void openPage(String urlKey) {
        System.out.println("DEBUG: Feature beží vo vlákne: " + Thread.currentThread().getId());
        String resolvedUrl = ConfigLoader.get(urlKey);
        // Uložíme finálnu podobu kroku pre reportér
        StepContext.setResolvedName("otvorím stránku \"" + resolvedUrl + "\"");
        open(resolvedUrl);
        Selenide.sleep(5000);
    }

    @When("prihlásim sa ako {string} s heslom {string}")
    public void login(String user, String password) {
        $(By.id("user-name")).setValue(user);
        $(By.id("password")).setValue(password);
        $(By.id("login-button")).click();
    }

    @Then("vidím hlavný zoznam produktov")
    public void verifyInventory() {
        $(".inventory_list").shouldBe(Condition.visible);
    }

    @Then("vidím chybovú správu {string}")
    public void verifyError(String message) {
        $("[data-test='error']").shouldHave(Condition.text(message));
    }

    @When("pridám prvý produkt do košíka")
    public void addFirstProduct() {
        $(".btn_inventory").click();
    }

    @Then("ikona košíka ukazuje {string} produkt")
    public void verifyCart(String count) {
        $(".shopping_cart_badge").shouldHave(Condition.text(count));
    }
}