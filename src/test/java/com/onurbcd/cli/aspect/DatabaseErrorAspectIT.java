package com.onurbcd.cli.aspect;

import com.onurbcd.cli.CliApp;
import com.onurbcd.cli.PostgresContainerConfig;
import com.onurbcd.cli.command.DayCommand;
import com.onurbcd.cli.dto.day.CreateMonthDto;
import com.onurbcd.cli.enums.ErrorCode;
import com.onurbcd.cli.exception.ApiException;
import com.onurbcd.cli.service.DayService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.shell.core.command.CommandRegistry;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/**
 * Full application context: proves that the aspect proxies a real command bean, that Spring Shell still registers
 * the proxied command, and that a database error raised inside it reaches the caller as a domain message.
 */
// The non-interactive runner needs a command to run; "help" is read-only and keeps the start-up quiet.
@SpringBootTest(classes = CliApp.class, args = "help", properties = "spring.shell.interactive.enabled=false")
@Import(PostgresContainerConfig.class)
@DisplayName("DatabaseErrorAspect in the application context")
class DatabaseErrorAspectIT {

    @DynamicPropertySource
    static void environment(DynamicPropertyRegistry registry) {
        var owner = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------"));

        registry.add("CLI_DB_USERNAME", () -> "unused");
        registry.add("CLI_DB_PASSWORD", () -> "unused");
        registry.add("CLI_CRYPTO_KEY", () -> Base64.getEncoder().encodeToString(new byte[32]));
        registry.add("CLI_STORAGE_PATH", () -> tempDirectory("storage", owner));
        registry.add("CLI_FILES_PATH", () -> tempDirectory("files", owner));
    }

    private static String tempDirectory(String name, java.nio.file.attribute.FileAttribute<?> attribute) {
        try {
            return Files.createTempDirectory(name, attribute).toString();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Autowired
    private DayCommand dayCommand;
    @Autowired
    private CommandRegistry commandRegistry;
    @MockitoBean
    private DayService dayService;

    @Test
    void givenCommandBean_whenContextStarts_shouldBeProxiedAndStillRegisteredInTheShell() {
        assertThat(AopUtils.isAopProxy(dayCommand)).isTrue();
        assertThat(commandRegistry.getCommandByName("day-create")).isNotNull();
    }

    @Test
    void givenDatabaseErrorInsideCommand_whenCall_shouldSurfaceAsDomainError() {
        var server = new ServerErrorMessage(
                "SERROR\0C23505\0Mduplicate key value violates unique constraint \"uc_day_calendar_date\"\0"
                        + "DKey (calendar_date)=(2026-03-01) already exists.\0tday\0nuc_day_calendar_date\0");
        doThrow(new DataIntegrityViolationException("raw", new PSQLException(server)))
                .when(dayService).createMonth(any(CreateMonthDto.class));

        assertThatThrownBy(() -> dayCommand.create((short) 2026, (short) 3))
                .isInstanceOfSatisfying(ApiException.class, error -> {
                    assertThat(error.getError()).isEqualTo(ErrorCode.DB_CONSTRAINT_VIOLATION);
                    assertThat(error.getMessage()).isEqualTo("Could not save the day: this day already exists");
                });
    }

    @Test
    void givenUnrelatedErrorInsideCommand_whenCall_shouldPropagateUnchanged() {
        var error = new IllegalStateException("boom");
        doThrow(error).when(dayService).createMonth(any(CreateMonthDto.class));

        assertThatThrownBy(() -> dayCommand.create((short) 2026, (short) 3)).isSameAs(error);
    }
}
