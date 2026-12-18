package com.github.fecrol.assertzilla.unit;

import com.github.fecrol.assertzilla.PlaywrightBrowserTypeFactory;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.AssertionsForClassTypes;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.util.Map;

@Tags({
        @Tag("unit")
})
@DisplayName("Playwright Browser Type Factory Tests")
public class PlaywrightBrowserTypeFactoryTests {

    private Playwright playwrightMock;
    private Map<String, BrowserType> browserTypeMocks;

    @BeforeEach
    void beforeEach() {
        playwrightMock = Mockito.mock(Playwright.class);
        BrowserType chromium = Mockito.mock(BrowserType.class, "chromium");
        BrowserType firefox = Mockito.mock(BrowserType.class, "firefox");
        BrowserType webkit = Mockito.mock(BrowserType.class, "webkit");
        browserTypeMocks = Map.of(
                "chromium", chromium,
                "firefox", firefox,
                "webkit", webkit
        );

        Mockito.when(playwrightMock.chromium()).thenReturn(chromium);
        Mockito.when(playwrightMock.firefox()).thenReturn(firefox);
        Mockito.when(playwrightMock.webkit()).thenReturn(webkit);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // using upper case args as the factory class should turn them to lower case for the switch case
            "CHROMIUM",
            "FIREFOX",
            "WEBKIT",
    })
    @DisplayName("Supported browser type argument returns valid Browser Type instance")
    void supportedBrowserTypeReturnsValidBrowserTypeInstance(String browserTypeArg) {
        // when
        BrowserType browserType = PlaywrightBrowserTypeFactory.create(playwrightMock, browserTypeArg);

        // then
        Assertions.assertThat(browserType).isSameAs(browserTypeMocks.get(browserTypeArg.toLowerCase()));
    }

    @Test
    @DisplayName("Null browser type should throw Illegal Argument Exception")
    void nullBrowserTypeShouldThrowIllegalArgumentException() {
        // given
        String browserType = null;

        // then
        AssertionsForClassTypes
                .assertThatThrownBy(() -> PlaywrightBrowserTypeFactory.create(playwrightMock, browserType))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("browserType cannot be null!");
    }

    @Test
    @DisplayName("Unsupported browser type value should throw Illegal Argument Exception")
    void unsupportedBrowserTypeArgValueShouldThrowIllegalArgumentException() {
        // given
        String browserType = "unsupported-browser-type";

        // then
        AssertionsForClassTypes
                .assertThatThrownBy(() -> PlaywrightBrowserTypeFactory.create(playwrightMock, browserType))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(String.format("Browser type %s not supported!", browserType));
    }
}
