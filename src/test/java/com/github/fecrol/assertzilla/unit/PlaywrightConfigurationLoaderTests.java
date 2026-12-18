package com.github.fecrol.assertzilla.unit;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.github.fecrol.assertzilla.ConfigurationLoader;
import com.github.fecrol.assertzilla.PlaywrightConfiguration;
import com.github.fecrol.assertzilla.PlaywrightConfigurationLoader;
import com.microsoft.playwright.options.*;
import io.smallrye.config.Config;
import io.smallrye.config.SmallRyeConfigBuilder;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.*;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@Tags({
        @Tag("unit")
})
@DisplayName("Playwright Configuration Loader Tests")
public class PlaywrightConfigurationLoaderTests {

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;
    private ConfigurationLoader playwrightConfigurationLoader;

    @BeforeEach
    void beforeEach() {
        logger = (Logger) LoggerFactory.getLogger(PlaywrightConfigurationLoader.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        SmallRyeConfigBuilder configurationBuilder = new SmallRyeConfigBuilder().addDefaultSources().addDefaultInterceptors();
        playwrightConfigurationLoader = new PlaywrightConfigurationLoader(configurationBuilder);
    }

    @AfterEach
    void afterEach() {
        logger.detachAppender(appender);
        appender.stop();
    }

    @Test
    @DisplayName("Default configuration should load successfully when found in resources")
    void defaultConfigurationShouldLoadSuccessfullyWhenFoundInResources() {
        // when
        playwrightConfigurationLoader.loadConfiguration(null);

        // then
        Assertions.assertThat(appender.list).satisfiesOnlyOnce(event -> {
            Assertions.assertThat(event.getLevel()).isEqualTo(Level.INFO);
            Assertions
                    .assertThat(event.getFormattedMessage())
                    .isEqualToIgnoringCase("Playwright configuration playwright.config.yml loaded successfully.");
        });
    }

    @Test
    @DisplayName("Environment specific configuration should load successfully when found in resources")
    void environmentSpecificConfigurationIndicatedViaEnvironmentVariablesShouldLoadSuccessfullyWhenFoundInResources() {
        // given
        String playwrightEnvSpecificConfig = "env-specific";

        // when
        playwrightConfigurationLoader.loadConfiguration(playwrightEnvSpecificConfig);

        // then
        Assertions.assertThat(appender.list).satisfiesOnlyOnce(event -> {
            Assertions.assertThat(event.getLevel()).isEqualTo(Level.INFO);
            Assertions
                    .assertThat(event.getFormattedMessage())
                    .isEqualToIgnoringCase(String.format(
                            "Playwright configuration playwright-%s.config.yml loaded successfully.",
                            playwrightEnvSpecificConfig
                    ));
        });
    }

    @Test
    @DisplayName("Default and environment specific configurations should both load when found in resources")
    void defaultAndEnvironmentSpecificConfigurationsShouldBothLoadWhenFoundInResources() {
        // given
        String playwrightEnvSpecificConfig = "env-specific";

        // when
        playwrightConfigurationLoader.loadConfiguration(playwrightEnvSpecificConfig);

        // then
        Assertions.assertThat(appender.list).satisfiesExactlyInAnyOrder(
                defaultConfigEvent -> {
                    Assertions.assertThat(defaultConfigEvent.getLevel()).isEqualTo(Level.INFO);
                    Assertions
                            .assertThat(defaultConfigEvent.getFormattedMessage())
                            .isEqualToIgnoringCase("Playwright configuration playwright.config.yml loaded successfully.");
                },
                envSpecificConfigEvent -> {
                    Assertions.assertThat(envSpecificConfigEvent.getLevel()).isEqualTo(Level.INFO);
                    Assertions
                            .assertThat(envSpecificConfigEvent.getFormattedMessage())
                            .isEqualToIgnoringCase(String.format(
                                    "Playwright configuration playwright-%s.config.yml loaded successfully.",
                                    playwrightEnvSpecificConfig
                            ));
                }
        );
    }

    @Test
    @DisplayName("Warning message should be logged when environment specific configuration is not found in resources")
    void warningMessageShouldBeLoggedWhenEnvironmentSpecificConfigurationIsNotFoundInResources() {
        // given
        String nonExistentConfiguration = "non-existent";

        // when
        playwrightConfigurationLoader.loadConfiguration(nonExistentConfiguration);

        // then
        Assertions.assertThat(appender.list).satisfiesOnlyOnce(event -> {
            Assertions.assertThat(event.getLevel()).isEqualTo(Level.WARN);
            Assertions
                    .assertThat(event.getFormattedMessage())
                    .isEqualToIgnoringCase(String.format(
                            "Playwright configuration playwright-%s.config.yml not found under resources.",
                            nonExistentConfiguration
                    ));
        });
    }

    @Test
    @DisplayName("Loaded configuration should map to POJO model successfully")
    void loadedConfigurationShouldMapToPojoModelSuccessfully() {
        // given
        Config configuration = playwrightConfigurationLoader.loadConfiguration(null);

        // then
        assertDoesNotThrow(() -> configuration.getConfigMapping(PlaywrightConfiguration.class));
    }

    @Test
    @DisplayName("Default configuration values should be set successfully")
    void defaultConfigurationValuesShouldBeSetSuccessfully() {
        // given
        Config configuration = playwrightConfigurationLoader.loadConfiguration(null);

        // when
        PlaywrightConfiguration playwrightConfiguration = configuration.getConfigMapping(PlaywrightConfiguration.class);
        PlaywrightConfiguration.Playwright.Browser browserFromConfig = playwrightConfiguration.playwright().browser();

        // then
        SoftAssertions.assertSoftly($ -> {
            $.assertThat(browserFromConfig.type()).isEqualToIgnoringCase("chromium");
            $.assertThat(browserFromConfig.launchOptions().headless()).isTrue();
            $.assertThat(browserFromConfig.launchOptions().ignoreAllDefaultArgs()).isFalse();
            $.assertThat(browserFromConfig.launchOptions().slowMo()).isEqualTo(0);
            $.assertThat(browserFromConfig.launchOptions().timeout()).isEqualTo(30000);
            $.assertThat(browserFromConfig.contextOptions().colorScheme()).isEqualTo(ColorScheme.LIGHT);
            $.assertThat(browserFromConfig.contextOptions().defaultNavigationTimeout()).isEqualTo(30000);
            $.assertThat(browserFromConfig.contextOptions().defaultTimeout()).isEqualTo(30000);
        });
    }

    @Test
    @DisplayName("Default configuration values should be overridable by environment specific configuration values")
    void defaultConfigurationValuesShouldBeOverridable() {
        // given
        Config configuration = playwrightConfigurationLoader.loadConfiguration("override-default-properties");

        // when
        PlaywrightConfiguration playwrightConfiguration = configuration.getConfigMapping(PlaywrightConfiguration.class);
        PlaywrightConfiguration.Playwright.Browser browserFromConfig = playwrightConfiguration.playwright().browser();

        // then
        SoftAssertions.assertSoftly($ -> {
            $.assertThat(browserFromConfig.type()).isEqualToIgnoringCase("firefox");
            $.assertThat(browserFromConfig.launchOptions().headless()).isFalse();
            $.assertThat(browserFromConfig.launchOptions().ignoreAllDefaultArgs()).isTrue();
            $.assertThat(browserFromConfig.launchOptions().slowMo()).isEqualTo(20000);
            $.assertThat(browserFromConfig.launchOptions().timeout()).isEqualTo(10000);
            $.assertThat(browserFromConfig.contextOptions().colorScheme()).isEqualTo(ColorScheme.DARK);
            $.assertThat(browserFromConfig.contextOptions().defaultNavigationTimeout()).isEqualTo(0);
            $.assertThat(browserFromConfig.contextOptions().defaultTimeout()).isEqualTo(60000);
        });
    }

    @Test
    @DisplayName("Optional configuration values should not be set by default")
    void optionalConfigurationValuesShouldNotBeSetByDefault() {
        // given
        Config configuration = playwrightConfigurationLoader.loadConfiguration(null);

        // when
        PlaywrightConfiguration playwrightConfiguration = configuration.getConfigMapping(PlaywrightConfiguration.class);

        // then
        SoftAssertions.assertSoftly($ -> {
            $.assertThat(playwrightConfiguration.playwright().createOptions().isPresent()).isFalse();

            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().args().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().artifactsDir().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().channel().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().chromiumSandbox().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().downloadsPath().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().env().isEmpty()).isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().executablePath().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().firefoxUserPrefs().isEmpty()).isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().handleSIGHUP().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().handleSIGINT().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().handleSIGTERM().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().ignoreDefaultArgs().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().proxy().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().tracesDir().isPresent()).isFalse();

            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().acceptDownloads().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().baseUrl().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().bypassCsp().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().clientCertificates().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().contrast().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().deviceScaleFactor().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().extraHttpHeaders().isEmpty()).isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().forcedColors().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().geolocation().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().hasTouch().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().httpCredentials().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().ignoreHttpsErrors().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().isMobile().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().javaScriptEnabled().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().locale().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().offline().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().permissions().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().proxy().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarContent().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarMode().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarOmitContent().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarPath().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarUrlFilter().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordVideoDir().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordVideoSize().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().reducedMotion().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().screenSize().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().serviceWorkers().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().storageState().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().storageStatePath().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().strictSelectors().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().timezoneId().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().userAgent().isPresent()).isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().viewportSize().isPresent()).isFalse();
        });
    }

    @Test
    @DisplayName("Optional configuration values should be settable")
    void optionalConfigurationValuesShouldBeSettable() {
        // given
        Config configuration = playwrightConfigurationLoader.loadConfiguration("override-optional-properties");

        // when
        PlaywrightConfiguration playwrightConfiguration = configuration.getConfigMapping(PlaywrightConfiguration.class);

        // then
        SoftAssertions.assertSoftly($ -> {
            $.assertThat(playwrightConfiguration.playwright().createOptions().orElseThrow().env())
                    .isNotEmpty()
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            "ENV_VAR_1", "env-var-value-1",
                            "ENV_VAR_2", "env-var-value-2"
                    ));

            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().args().orElseThrow())
                    .isNotEmpty()
                    .containsExactly("arg 1", "arg 2", "arg 3", "arg 4");
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().artifactsDir().orElseThrow().toString())
                    .isNotEmpty()
                    .isEqualToIgnoringCase(String.join(File.separator, ".", "dummy", "path"));
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().channel().orElseThrow())
                    .isEqualToIgnoringCase("test channel");
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().chromiumSandbox().orElseThrow())
                    .isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().downloadsPath().orElseThrow().toString())
                    .isNotEmpty()
                    .isEqualToIgnoringCase(String.join(File.separator, ".", "dummy", "downloads", "path"));
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().env())
                    .isNotEmpty()
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            "BROWSER_ENV_VAR_1", "browser-env-var-value-1",
                            "BROWSER_ENV_VAR_2", "browser-env-var-value-2",
                            "BROWSER_ENV_VAR_3", "browser-env-var-value-3"
                    ));
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().executablePath().orElseThrow().toString())
                    .isNotEmpty()
                    .isEqualToIgnoringCase(String.join(File.separator, ".", "dummy", "executable", "path"));
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().firefoxUserPrefs())
                    .isNotEmpty()
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            "user-pref-1", "user-pref-value-1",
                            "user-pref-2", "user-pref-value-2"
                    ));
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().handleSIGHUP().orElseThrow())
                    .isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().handleSIGINT().orElseThrow())
                    .isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().handleSIGTERM().orElseThrow())
                    .isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().ignoreDefaultArgs().orElseThrow())
                    .isNotEmpty()
                    .containsExactly("--headless", "--incognito");
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().proxy().orElseThrow())
                    .returns("www.my-proxy.io", PlaywrightConfiguration.Playwright.Browser.Proxy::server)
                    .returns("hello", proxy -> proxy.bypass().orElseThrow())
                    .returns("my-secret-username", proxy -> proxy.username().orElseThrow())
                    .returns("my-secret-password", proxy -> proxy.password().orElseThrow());
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().proxy().orElseThrow().server())
                    .isNotEmpty()
                    .isEqualToIgnoringCase("www.my-proxy.io");
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().proxy().orElseThrow().bypass().orElseThrow())
                    .isNotEmpty()
                    .isEqualToIgnoringCase("hello");
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().proxy().orElseThrow().username().orElseThrow())
                    .isNotEmpty()
                    .isEqualToIgnoringCase("my-secret-username");
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().proxy().orElseThrow().password().orElseThrow())
                    .isNotEmpty()
                    .isEqualToIgnoringCase("my-secret-password");
            $.assertThat(playwrightConfiguration.playwright().browser().launchOptions().tracesDir().orElseThrow().toString())
                    .isNotEmpty()
                    .isEqualToIgnoringCase(String.join(File.separator, ".", "dummy", "traces", "dir", "path"));

            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().acceptDownloads().orElseThrow())
                    .isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().baseUrl().orElseThrow())
                    .isEqualToIgnoringCase("https://www.my-dummy-site.io");
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().bypassCsp().orElseThrow())
                    .isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().clientCertificates().orElseThrow())
                    .isNotEmpty()
                    .first()
                    .returns(
                            "https://client-cert.my-dummy-site.io",
                            PlaywrightConfiguration.Playwright.Browser.ContextOptions.ClientCertificate::origin
                    )
                    .returns(
                            Optional.of(Path.of("./certs/client.crt")),
                            PlaywrightConfiguration.Playwright.Browser.ContextOptions.ClientCertificate::certPath
                    )
                    .returns(
                            Optional.of(Path.of("./certs/client.key")),
                            PlaywrightConfiguration.Playwright.Browser.ContextOptions.ClientCertificate::keyPath
                    )
                    .returns(
                            Optional.of(Path.of("./certs/client.pfx")),
                            PlaywrightConfiguration.Playwright.Browser.ContextOptions.ClientCertificate::pfxPath
                    )
                    .returns(
                            Optional.of("my-key-passphrase"),
                            PlaywrightConfiguration.Playwright.Browser.ContextOptions.ClientCertificate::passphrase
                    );
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().contrast().orElseThrow())
                    .isEqualTo(Contrast.MORE);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().deviceScaleFactor().orElseThrow())
                    .isEqualTo(12345678);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().extraHttpHeaders())
                    .isNotEmpty()
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            "Content-Type", "application/json",
                            "Host", "https://www.my-fake-host",
                            "User-Agent", "Mozilla"
                    ));
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().forcedColors().orElseThrow())
                    .isEqualTo(ForcedColors.ACTIVE);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().geolocation().orElseThrow())
                    .returns(123.23, PlaywrightConfiguration.Playwright.Browser.ContextOptions.Geolocation::latitude)
                    .returns(321.32, PlaywrightConfiguration.Playwright.Browser.ContextOptions.Geolocation::longitude)
                    .returns(100.01, geolocation -> geolocation.accuracy().orElseThrow());
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().hasTouch().orElseThrow())
                    .isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().httpCredentials().orElseThrow())
                    .returns(
                            "super.secret.username",
                            PlaywrightConfiguration.Playwright.Browser.ContextOptions.HttpCredentials::username
                    )
                    .returns(
                            "super.secret.password",
                            PlaywrightConfiguration.Playwright.Browser.ContextOptions.HttpCredentials::password
                    )
                    .returns(
                            "https://www.super-secret-origin.com",
                            httpCredentials -> httpCredentials.origin().orElseThrow()
                    )
                    .returns(
                            HttpCredentialsSend.UNAUTHORIZED,
                            httpCredentials -> httpCredentials.send().orElseThrow()
                    );
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().ignoreHttpsErrors().orElseThrow())
                    .isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().isMobile().orElseThrow())
                    .isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().javaScriptEnabled().orElseThrow())
                    .isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().locale().orElseThrow())
                    .isEqualToIgnoringCase("en_GB");
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().offline().orElseThrow())
                    .isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().permissions().orElseThrow())
                    .isNotEmpty()
                    .containsExactly("Permission 1", "Permission 2", "Permission 3");
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().proxy().orElseThrow())
                    .returns("www.my-other-proxy.io", PlaywrightConfiguration.Playwright.Browser.Proxy::server)
                    .returns("hello-there", proxy -> proxy.bypass().orElseThrow())
                    .returns("my-other-secret-username", proxy -> proxy.username().orElseThrow())
                    .returns("my-other-secret-password", proxy -> proxy.password().orElseThrow());
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarContent().orElseThrow())
                    .isEqualTo(HarContentPolicy.EMBED);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarMode().orElseThrow())
                    .isEqualTo(HarMode.MINIMAL);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarOmitContent().orElseThrow())
                    .isFalse();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarPath().orElseThrow().toString())
                    .isEqualToIgnoringCase(String.join(File.separator, ".", "record", "har", "path"));
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordHarUrlFilter().orElseThrow())
                    .isEqualToIgnoringCase("/orders/**/*");
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordVideoDir().orElseThrow().toString())
                    .isEqualToIgnoringCase(String.join(File.separator, ".", "record", "video", "dir"));
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().recordVideoSize().orElseThrow())
                    .returns(400, PlaywrightConfiguration.Playwright.Browser.ContextOptions.ScreenRelatedSize::width)
                    .returns(200, PlaywrightConfiguration.Playwright.Browser.ContextOptions.ScreenRelatedSize::height);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().reducedMotion().orElseThrow())
                    .isEqualTo(ReducedMotion.NO_PREFERENCE);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().screenSize().orElseThrow())
                    .returns(600, PlaywrightConfiguration.Playwright.Browser.ContextOptions.ScreenRelatedSize::width)
                    .returns(300, PlaywrightConfiguration.Playwright.Browser.ContextOptions.ScreenRelatedSize::height);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().serviceWorkers().orElseThrow())
                    .isEqualTo(ServiceWorkerPolicy.BLOCK);
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().storageState().orElseThrow())
                    .isEqualToIgnoringCase("my storage state");
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().storageStatePath().orElseThrow().toString())
                    .isEqualToIgnoringCase(String.join(File.separator, ".", "storage", "state", "path"));
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().strictSelectors().orElseThrow())
                    .isTrue();
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().timezoneId().orElseThrow())
                    .isEqualToIgnoringCase("London");
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().userAgent().orElseThrow())
                    .isEqualToIgnoringCase("Mozilla");
            $.assertThat(playwrightConfiguration.playwright().browser().contextOptions().viewportSize().orElseThrow())
                    .returns(800, PlaywrightConfiguration.Playwright.Browser.ContextOptions.ScreenRelatedSize::width)
                    .returns(400, PlaywrightConfiguration.Playwright.Browser.ContextOptions.ScreenRelatedSize::height);
        });
    }
}