package com.onurbcd.cli.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import java.io.IOException;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("version command configuration")
class VersionCommandConfigurationTest {

    private static final String PREFIX = "spring.shell.command.version.";

    @Nested
    @DisplayName("application.yml")
    class ApplicationYaml {

        private final Properties props = load();

        private static Properties load() {
            var factory = new YamlPropertiesFactoryBean();
            factory.setResources(new ClassPathResource("application.yml"));

            return factory.getObject();
        }

        @ParameterizedTest(name = "{0} should be enabled")
        @ValueSource(strings = {
            "enabled",
            "show-build-name",
            "show-build-version",
            "show-git-branch",
            "show-git-short-commit-id",
            "show-git-commit-time"
        })
        @DisplayName("should show the useful build and Git fields")
        void shouldEnableUsefulFields(String key) {
            assertThat(props.getProperty(PREFIX + key)).isEqualTo("true");
        }

        @ParameterizedTest(name = "{0} should stay unset")
        @ValueSource(strings = {"show-build-time", "show-build-group", "show-build-artifact", "show-git-commit-id"})
        @DisplayName("should not show fields that add no information (reproducible build time, redundant ids)")
        void shouldNotEnableNoisyFields(String key) {
            assertThat(props.getProperty(PREFIX + key)).isNull();
        }
    }

    @Nested
    @DisplayName("build output")
    class BuildOutput {

        @Test
        @DisplayName("should generate build-info.properties with the project version")
        void shouldGenerateBuildInfo() throws IOException {
            var info = PropertiesLoaderUtils.loadProperties(new ClassPathResource("META-INF/build-info.properties"));

            assertThat(info.getProperty("build.name")).isEqualTo("cli");
            assertThat(info.getProperty("build.version")).isNotBlank();
        }

        @Test
        @DisplayName("should generate git.properties with branch, short commit and commit time")
        void shouldGenerateGitProperties() throws IOException {
            var git = PropertiesLoaderUtils.loadProperties(new ClassPathResource("git.properties"));

            assertThat(git.getProperty("git.branch")).isNotBlank();
            assertThat(git.getProperty("git.commit.id.abbrev")).isNotBlank();
            assertThat(git.getProperty("git.commit.time")).isNotBlank();
        }
    }
}
