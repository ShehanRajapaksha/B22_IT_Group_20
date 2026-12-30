package lk.ac.mrt.itqa.categoryautomation.support;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

public final class Browsers {
    private Browsers() {}

    public static WebDriver chrome() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1440,1000");
        if (Boolean.parseBoolean(System.getProperty("headless", "true"))) {
            options.addArguments("--headless");
        }
        return new ChromeDriver(options);
    }
}
