package com.github.fecrol.assertzilla;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;

public class PlaywrightBrowserTypeFactory {

    public static BrowserType create(Playwright playwright, String browserType) {
        if (browserType == null) {
            throw new IllegalArgumentException("browserType cannot be null!");
        }

        BrowserType playwrightBrowserType;
        browserType = browserType.toLowerCase().trim();

        switch (browserType) {
            case "chromium" -> playwrightBrowserType = playwright.chromium();
            case "firefox" -> playwrightBrowserType = playwright.firefox();
            case "webkit" -> playwrightBrowserType = playwright.webkit();
            default -> throw new IllegalArgumentException(String.format("Browser type %s not supported!", browserType));
        }

        return playwrightBrowserType;
    }
}
