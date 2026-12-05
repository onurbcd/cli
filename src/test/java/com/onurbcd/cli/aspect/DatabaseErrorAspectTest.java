package com.onurbcd.cli.aspect;

import com.onurbcd.cli.enums.ErrorCode;
import com.onurbcd.cli.exception.ApiException;
import com.onurbcd.cli.exception.DatabaseErrorTranslator;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseErrorAspectTest {

    @Mock
    private DatabaseErrorTranslator translator;
    @Mock
    private ProceedingJoinPoint joinPoint;
    @Mock
    private Signature signature;

    private DatabaseErrorAspect aspect;

    @BeforeEach
    void setUp() {
        aspect = new DatabaseErrorAspect(translator);
    }

    @Nested
    @DisplayName("translateDatabaseErrors")
    class TranslateDatabaseErrors {

        @Test
        void givenCommandSucceeds_whenAdvise_shouldReturnItsResultUntouched() throws Throwable {
            when(joinPoint.proceed()).thenReturn("done");

            var result = aspect.translateDatabaseErrors(joinPoint);

            assertThat(result).isEqualTo("done");
            verify(joinPoint).proceed();
            verifyNoMoreInteractions(joinPoint);
            verifyNoInteractions(translator);
        }

        @Test
        void givenDomainError_whenAdvise_shouldRethrowTheSameExceptionWithoutTranslating() throws Throwable {
            var error = new ApiException(ErrorCode.BILL_ALREADY_PAID);
            when(joinPoint.proceed()).thenThrow(error);

            assertThatThrownBy(() -> aspect.translateDatabaseErrors(joinPoint)).isSameAs(error);

            verify(joinPoint).proceed();
            verifyNoMoreInteractions(joinPoint);
            verifyNoInteractions(translator);
        }

        @Test
        void givenDatabaseError_whenAdvise_shouldThrowTheTranslatedException() throws Throwable {
            var error = new DataIntegrityViolationException("raw database text");
            var translated = new ApiException(ErrorCode.DB_CONSTRAINT_UNKNOWN, "save", "the record");
            when(joinPoint.proceed()).thenThrow(error);
            when(translator.translate(error)).thenReturn(Optional.of(translated));
            when(joinPoint.getSignature()).thenReturn(signature);
            when(signature.getName()).thenReturn("save");

            assertThatThrownBy(() -> aspect.translateDatabaseErrors(joinPoint)).isSameAs(translated);

            verify(joinPoint).proceed();
            verify(joinPoint).getSignature();
            verify(translator).translate(error);
            verify(signature).getName();
            verifyNoMoreInteractions(joinPoint, translator, signature);
        }

        @Test
        void givenUntranslatableError_whenAdvise_shouldRethrowTheOriginal() throws Throwable {
            var error = new IllegalStateException("not a database problem");
            when(joinPoint.proceed()).thenThrow(error);
            when(translator.translate(error)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> aspect.translateDatabaseErrors(joinPoint)).isSameAs(error);

            verify(joinPoint).proceed();
            verify(translator).translate(error);
            verifyNoMoreInteractions(joinPoint, translator);
        }

        @Test
        void givenCheckedException_whenAdvise_shouldPropagateWithoutTranslating() throws Throwable {
            var error = new java.io.IOException("disk");
            when(joinPoint.proceed()).thenThrow(error);

            assertThatThrownBy(() -> aspect.translateDatabaseErrors(joinPoint)).isSameAs(error);

            verifyNoInteractions(translator);
        }
    }
}
