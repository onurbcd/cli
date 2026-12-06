package com.onurbcd.cli.aspect;

import com.onurbcd.cli.exception.ApiException;
import com.onurbcd.cli.exception.DatabaseErrorTranslator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Replaces the database errors raised while a shell command runs with domain messages.
 *
 * <p>The constraint violation is raised when the service transaction commits, which is above the service proxy, so the
 * command is the first place where it can be translated. Spring Shell has no exception resolver hook to do it
 * centrally.
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class DatabaseErrorAspect {

    private final DatabaseErrorTranslator translator;

    @Around("@annotation(org.springframework.shell.core.command.annotation.Command)")
    public Object translateDatabaseErrors(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            return joinPoint.proceed();
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            var translated = translator.translate(e);

            if (translated.isEmpty()) {
                throw e;
            }

            // The translated message is logged, never the original one: it carries the rejected values.
            log.warn("Database rule violated in {}: {}", joinPoint.getSignature().getName(), translated.get().getMessage());
            throw translated.get();
        }
    }
}
