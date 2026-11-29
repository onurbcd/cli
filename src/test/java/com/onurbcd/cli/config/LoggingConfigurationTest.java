package com.onurbcd.cli.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("logging configuration")
class LoggingConfigurationTest {

    private static final String ROOT_LEVEL = "logging.level.root";
    private static final String APP_LEVEL = "logging.level.com.onurbcd.cli";
    private static final String CONSOLE_THRESHOLD = "logging.threshold.console";

    private static Properties load(String file) {
        var factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource(file));

        return factory.getObject();
    }

    @Nested
    @DisplayName("default profile")
    class DefaultProfile {

        private final Properties props = load("application.yml");

        @Test
        @DisplayName("should keep diagnostics: root WARN, application INFO, never OFF")
        void shouldKeepDiagnosticLevels() {
            assertThat(props.getProperty(ROOT_LEVEL)).isEqualTo("WARN");
            assertThat(props.getProperty(APP_LEVEL)).isEqualTo("INFO");
        }

        @Test
        @DisplayName("should show only errors on the interactive console")
        void shouldLimitConsoleToErrors() {
            assertThat(props.getProperty(CONSOLE_THRESHOLD)).isEqualTo("ERROR");
        }

        @Test
        @DisplayName("should write to a rotating file with bounded size")
        void shouldConfigureRotatingFile() {
            assertThat(props.getProperty("logging.file.name")).isEqualTo("${CLI_LOG_PATH:logs}/cli.log");
            assertThat(props.getProperty("logging.logback.rollingpolicy.max-file-size")).isEqualTo("10MB");
            assertThat(props.getProperty("logging.logback.rollingpolicy.max-history")).isEqualTo("14");
            assertThat(props.getProperty("logging.logback.rollingpolicy.total-size-cap")).isEqualTo("100MB");
        }
    }

    @Nested
    @DisplayName("dev profile")
    class DevProfile {

        private final Properties props = load("application-dev.yml");

        @Test
        @DisplayName("should raise application logs to DEBUG and log SQL without bound values")
        void shouldEnableDebug() {
            assertThat(props.getProperty(APP_LEVEL)).isEqualTo("DEBUG");
            assertThat(props.getProperty("logging.level.org.hibernate.SQL")).isEqualTo("DEBUG");
            assertThat(props.getProperty("logging.level.org.flywaydb")).isEqualTo("INFO");
            assertThat(props.stringPropertyNames()).noneMatch(name -> name.contains("org.hibernate.orm.jdbc.bind"));
        }

        @Test
        @DisplayName("should not override root level or the file settings")
        void shouldInheritRootAndFile() {
            assertThat(props.getProperty(ROOT_LEVEL)).isNull();
            assertThat(props.getProperty("logging.file.name")).isNull();
            assertThat(props.getProperty(CONSOLE_THRESHOLD)).isEqualTo("WARN");
        }
    }
}
