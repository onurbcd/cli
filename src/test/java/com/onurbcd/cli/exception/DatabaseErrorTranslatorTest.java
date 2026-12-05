package com.onurbcd.cli.exception;

import com.onurbcd.cli.enums.ErrorCode;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.GenericJDBCException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.postgresql.util.PSQLException;
import org.postgresql.util.PSQLState;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseErrorTranslatorTest {

    private static final String UNIQUE = "23505";
    private static final String FOREIGN_KEY = "23503";
    private static final String NOT_NULL = "23502";
    private static final String CHECK = "23514";
    private static final String TOO_LONG = "22001";
    private static final String EXCLUSION = "23P01";
    private static final String SECRET_VALUE = "top-secret-value";

    private DatabaseErrorTranslator translator;

    @BeforeEach
    void setUp() {
        translator = new DatabaseErrorTranslator();
    }

    /**
     * Builds the PSQLException the driver raises: the fields use the PostgreSQL error response layout (one letter
     * identifying the field, its value and a NUL terminator).
     */
    private static PSQLException psql(String state, String message, String table, String column, String constraint) {
        var raw = new StringBuilder("SERROR\0C").append(state).append('\0');
        append(raw, 'M', message);
        append(raw, 'D', "Key (name)=(" + SECRET_VALUE + ") already exists.");
        append(raw, 't', table);
        append(raw, 'c', column);
        append(raw, 'n', constraint);
        return new PSQLException(new ServerErrorMessage(raw.toString()));
    }

    private static void append(StringBuilder raw, char field, String value) {
        if (value != null) {
            raw.append(field).append(value).append('\0');
        }
    }

    private static DataIntegrityViolationException wrapped(PSQLException cause, String sql) {
        var hibernate = new GenericJDBCException("could not execute statement", cause, sql);
        return new DataIntegrityViolationException("could not execute statement", hibernate);
    }

    private void assertTranslated(Throwable error, ErrorCode code, String message) {
        var result = translator.translate(error);

        assertThat(result).hasValueSatisfying(exception -> {
            assertThat(exception.getError()).isEqualTo(code);
            assertThat(exception.getMessage()).isEqualTo(message);
            assertThat(exception.getMessage()).doesNotContain(SECRET_VALUE).doesNotContain("constraint").doesNotContain("Key (");
        });
    }

    @Nested
    @DisplayName("errors that are not integrity violations")
    class NotIntegrity {

        @Test
        void givenExceptionWithoutPsqlCause_whenTranslate_shouldReturnEmpty() {
            var error = new IllegalStateException("boom", new RuntimeException("inner"));

            assertThat(translator.translate(error)).isEmpty();
        }

        @Test
        void givenPsqlExceptionWithoutSqlState_whenTranslate_shouldReturnEmpty() {
            var error = new PSQLException("no state", null);

            assertThat(translator.translate(error)).isEmpty();
        }

        @ParameterizedTest
        @MethodSource("com.onurbcd.cli.exception.DatabaseErrorTranslatorTest#otherStates")
        void givenPsqlExceptionOfAnotherClass_whenTranslate_shouldReturnEmpty(String state) {
            var error = wrapped(psql(state, "relation does not exist", "category", null, null), "select 1");

            assertThat(translator.translate(error)).isEmpty();
        }

        @Test
        void givenCauseChainWithCycle_whenTranslate_shouldStopAndReturnEmpty() {
            var first = new CyclicException();
            var second = new CyclicException();
            first.setNext(second);
            second.setNext(first);

            assertThat(translator.translate(first)).isEmpty();
        }
    }

    static Stream<String> otherStates() {
        return Stream.of("42P01", "22012", "08006", "02000");
    }

    @Nested
    @DisplayName("unique and check violations")
    class UniqueAndCheck {

        static Stream<Arguments> operations() {
            return Stream.of(
                    Arguments.of("insert into category (id) values (?)", "create"),
                    Arguments.of("  INSERT into category (id) values (?)", "create"),
                    Arguments.of("update category set name = ?", "update"),
                    Arguments.of("UPDATE category set name = ?", "update"),
                    Arguments.of("select 1", "save"),
                    Arguments.of(null, "save"));
        }

        @ParameterizedTest
        @MethodSource("operations")
        void givenUniqueViolation_whenTranslate_shouldDescribeTheOperationAndTheCatalogReason(String sql, String verb) {
            var error = wrapped(psql(UNIQUE, "duplicate key value violates unique constraint \"uc_category_name\"",
                    "category", null, "uc_category_name"), sql);

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_VIOLATION,
                    "Could not " + verb + " the category: a category with this name already exists");
        }

        @Test
        void givenCheckViolation_whenTranslate_shouldUseTheCatalogReason() {
            var error = wrapped(psql(CHECK, "new row violates check constraint \"budget_ref_month_check\"", "budget",
                    null, "budget_ref_month_check"), "update budget set ref_month = ?");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_VIOLATION,
                    "Could not update the budget: the reference month must be between 1 and 12");
        }

        @Test
        void givenDeleteStatement_whenTranslate_shouldUseDeleteVerb() {
            var error = wrapped(psql(UNIQUE, "duplicate", "category", null, "uc_category_name"),
                    "delete from category where id = ?");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_VIOLATION,
                    "Could not delete the category: a category with this name already exists");
        }

        @Test
        void givenConstraintMissingFromCatalog_whenTranslate_shouldFallBackToGenericMessageWithTheTable() {
            var error = wrapped(psql(UNIQUE, "duplicate", "category", null, "uc_mystery"),
                    "insert into category (id) values (?)");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not create the category: the data violates a database rule");
        }

        @Test
        void givenUnknownTable_whenTranslate_shouldFallBackToGenericRecord() {
            var error = wrapped(psql(UNIQUE, "duplicate", null, null, "uc_mystery"), null);

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not save the record: the data violates a database rule");
        }

        @Test
        void givenExclusionViolation_whenTranslate_shouldFallBackToGenericMessage() {
            var error = wrapped(psql(EXCLUSION, "conflicting key value", "day", null, "uc_day_calendar_date"),
                    "insert into day (id) values (?)");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not create the day: the data violates a database rule");
        }

        @Test
        void givenNoServerMessage_whenTranslate_shouldFallBackToGenericRecord() {
            var error = new PSQLException("duplicate", PSQLState.UNIQUE_VIOLATION);

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not save the record: the data violates a database rule");
        }
    }

    @Nested
    @DisplayName("constraint name resolution")
    class ConstraintName {

        @Test
        void givenServerWithoutConstraintAndHibernateName_whenTranslate_shouldUseTheHibernateName() {
            var cause = psql(UNIQUE, "duplicate", "category", null, null);
            var hibernate = new ConstraintViolationException("violation", cause,
                    "insert into category (id) values (?)", "uc_category_name");

            // The Hibernate exception is found only through the cause chain, after an unrelated one.
            var chained = new DataIntegrityViolationException("outer", new WrappedException(hibernate));

            assertTranslated(chained, ErrorCode.DB_CONSTRAINT_VIOLATION,
                    "Could not create the category: a category with this name already exists");
        }

        @Test
        void givenHibernateExceptionWithoutName_whenTranslate_shouldReadTheNameFromTheMessage() {
            var cause = psql(UNIQUE, "duplicate key value violates unique constraint \"uc_source_name\"", "source",
                    null, null);
            var hibernate = new ConstraintViolationException("violation", cause, "update source set name = ?", null);

            assertTranslated(new DataIntegrityViolationException("outer", hibernate),
                    ErrorCode.DB_CONSTRAINT_VIOLATION, "Could not update the source: a source with this name already exists");
        }

        @Test
        void givenMessageWithoutConstraint_whenTranslate_shouldFallBackToGenericMessage() {
            var error = wrapped(psql(UNIQUE, "duplicate key", "source", null, null), "insert into source (id) values (?)");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not create the source: the data violates a database rule");
        }
    }

    @Nested
    @DisplayName("foreign key violations")
    class ForeignKey {

        @Test
        @DisplayName("referencing row written: the referenced row does not exist")
        void givenInsertOrUpdateMessage_whenTranslate_shouldReportMissingReference() {
            var error = wrapped(psql(FOREIGN_KEY,
                    "insert or update on table \"bill\" violates foreign key constraint \"fk_bill_day_id_3\"", "bill",
                    null, "fk_bill_day_id_3"), "insert into bill (id) values (?)");

            assertTranslated(error, ErrorCode.DB_REFERENCE_MISSING,
                    "Could not create the bill: the payment date it refers to does not exist");
        }

        @Test
        @DisplayName("referenced row deleted: it is still used by the referencing table")
        void givenUpdateOrDeleteMessage_whenTranslate_shouldReportReferenceInUse() {
            var error = wrapped(psql(FOREIGN_KEY,
                    "update or delete on table \"day\" violates foreign key constraint \"fk_bill_day_id_3\" on table \"bill\"",
                    "day", null, "fk_bill_day_id_3"), "delete from day where id = ?");

            assertTranslated(error, ErrorCode.DB_REFERENCE_IN_USE,
                    "Could not delete the day: it is still used as the payment date of bill records");
        }

        @Test
        @DisplayName("same constraint, other role: the message follows the constraint, not just the tables")
        void givenAnotherForeignKeyToTheSameTable_whenTranslate_shouldUseItsOwnRole() {
            var error = wrapped(psql(FOREIGN_KEY,
                    "update or delete on table \"day\" violates foreign key constraint \"fk_bill_day_id_2\" on table \"bill\"",
                    "day", null, "fk_bill_day_id_2"), "delete from day where id = ?");

            assertTranslated(error, ErrorCode.DB_REFERENCE_IN_USE,
                    "Could not delete the day: it is still used as the due date of bill records");
        }

        @Test
        @DisplayName("self referencing key is told apart by the server message")
        void givenSelfReferencingKeyOnParentSide_whenTranslate_shouldReportReferenceInUse() {
            var error = wrapped(psql(FOREIGN_KEY,
                    "update or delete on table \"category\" violates foreign key constraint \"fk_category_category_parent_id\" on table \"category\"",
                    "category", null, "fk_category_category_parent_id"), "delete from category where id = ?");

            assertTranslated(error, ErrorCode.DB_REFERENCE_IN_USE,
                    "Could not delete the category: it is still used as the parent category of category records");
        }

        @Test
        @DisplayName("self referencing key with an unrecognized message cannot be resolved")
        void givenSelfReferencingKeyWithUnknownMessage_whenTranslate_shouldReportLink() {
            var error = wrapped(psql(FOREIGN_KEY, "something else", "category", null,
                    "fk_category_category_parent_id"), "delete from category where id = ?");

            assertTranslated(error, ErrorCode.DB_REFERENCE_LINKED,
                    "Could not delete the category: it is linked to the parent category of category records");
        }

        static Stream<Arguments> unrecognizedMessages() {
            return Stream.of(
                    Arguments.of("raised by the referencing table", "bill", ErrorCode.DB_REFERENCE_MISSING,
                            "Could not delete the bill: the due date it refers to does not exist"),
                    Arguments.of("raised by the referenced table", "day", ErrorCode.DB_REFERENCE_IN_USE,
                            "Could not delete the day: it is still used as the due date of bill records"),
                    Arguments.of("raised by an unrelated table", "other", ErrorCode.DB_REFERENCE_LINKED,
                            "Could not delete the day: it is linked to the due date of bill records"),
                    Arguments.of("table not reported", null, ErrorCode.DB_REFERENCE_LINKED,
                            "Could not delete the day: it is linked to the due date of bill records"));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("unrecognizedMessages")
        void givenUnrecognizedMessage_whenTranslate_shouldDecideBySideOfTheTable(String name, String table,
                                                                                ErrorCode code, String message) {

            var error = wrapped(psql(FOREIGN_KEY, "unexpected wording", table, null, "fk_bill_day_id_2"),
                    "delete from day where id = ?");

            // The verb comes from the statement; the subject from the side that was resolved.
            assertTranslated(error, code, message);
        }

        @Test
        void givenForeignKeyMissingFromCatalog_whenTranslate_shouldFallBackToGenericMessage() {
            var error = wrapped(psql(FOREIGN_KEY, "insert or update on table \"bill\"", "bill", null, "fk_mystery"),
                    "insert into bill (id) values (?)");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not create the bill: the data violates a database rule");
        }

        @Test
        void givenForeignKeyStateWithNonForeignKeyConstraint_whenTranslate_shouldFallBackToGenericMessage() {
            var error = wrapped(psql(FOREIGN_KEY, "insert or update on table \"category\"", "category", null,
                    "uc_category_name"), "insert into category (id) values (?)");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not create the category: the data violates a database rule");
        }

        @Test
        void givenForeignKeyWithoutServerMessage_whenTranslate_shouldFallBackToGenericMessage() {
            var error = new PSQLException("fk", PSQLState.FOREIGN_KEY_VIOLATION);

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not save the record: the data violates a database rule");
        }

        @Test
        void givenConstraintNameOnlyFromHibernate_whenTranslate_shouldReportLinkBecauseTheSideIsUnknown() {
            var cause = new PSQLException("fk", PSQLState.FOREIGN_KEY_VIOLATION);
            var hibernate = new ConstraintViolationException("violation", cause, "delete from day where id = ?",
                    "fk_bill_day_id_2");

            assertTranslated(new DataIntegrityViolationException("outer", hibernate), ErrorCode.DB_REFERENCE_LINKED,
                    "Could not delete the day: it is linked to the due date of bill records");
        }

        @Test
        void givenServerMessageWithoutMessageText_whenTranslate_shouldDecideByTable() {
            var raw = "SERROR\0C23503\0tbill\0nfk_bill_day_id_2\0";
            var error = wrapped(new PSQLException(new ServerErrorMessage(raw)), "insert into bill (id) values (?)");

            assertTranslated(error, ErrorCode.DB_REFERENCE_MISSING,
                    "Could not create the bill: the due date it refers to does not exist");
        }
    }

    @Nested
    @DisplayName("not null violations")
    class NotNullViolation {

        @Test
        void givenColumn_whenTranslate_shouldNameTheHumanizedField() {
            var error = wrapped(psql(NOT_NULL,
                    "null value in column \"source_type\" of relation \"source\" violates not-null constraint",
                    "source", "source_type", null), "insert into source (id) values (?)");

            assertTranslated(error, ErrorCode.DB_NOT_NULL, "Could not create the source: the field 'source type' is mandatory");
        }

        @Test
        void givenNoColumn_whenTranslate_shouldFallBackToGenericMessage() {
            var error = wrapped(psql(NOT_NULL, "null value", "source", null, null), "update source set name = ?");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not update the source: the data violates a database rule");
        }

        @Test
        void givenNoServerMessage_whenTranslate_shouldFallBackToGenericMessage() {
            var error = new PSQLException("null", PSQLState.NOT_NULL_VIOLATION);

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not save the record: the data violates a database rule");
        }
    }

    @Nested
    @DisplayName("value too long")
    class TooLong {

        @Test
        void givenLengthInMessage_whenTranslate_shouldReportTheLimit() {
            var error = wrapped(psql(TOO_LONG, "value too long for type character varying(50)", null, null, null),
                    "insert into category (id) values (?)");

            assertTranslated(error, ErrorCode.DB_VALUE_TOO_LONG,
                    "Could not create the record: a value is longer than the allowed 50 characters");
        }

        @Test
        void givenLengthAndTable_whenTranslate_shouldNameTheTable() {
            var error = wrapped(psql(TOO_LONG, "value too long for type character varying(250)", "balance", null, null),
                    "update balance set description = ?");

            assertTranslated(error, ErrorCode.DB_VALUE_TOO_LONG,
                    "Could not update the balance: a value is longer than the allowed 250 characters");
        }

        @Test
        void givenMessageWithoutLength_whenTranslate_shouldFallBackToGenericMessage() {
            var error = wrapped(psql(TOO_LONG, "value too long", null, null, null), "insert into category (id) values (?)");

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not create the record: the data violates a database rule");
        }

        @Test
        void givenNoMessageText_whenTranslate_shouldFallBackToGenericMessage() {
            var error = new PSQLException(new ServerErrorMessage("SERROR\0C22001\0"));

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not save the record: the data violates a database rule");
        }

        @Test
        void givenNoServerMessage_whenTranslate_shouldFallBackToGenericMessage() {
            var error = new PSQLException("too long", PSQLState.STRING_DATA_RIGHT_TRUNCATION);

            assertTranslated(error, ErrorCode.DB_CONSTRAINT_UNKNOWN,
                    "Could not save the record: the data violates a database rule");
        }
    }
}
