package com.onurbcd.cli.persistency.repository;

import com.onurbcd.cli.enums.BalanceType;
import com.onurbcd.cli.enums.CurrencyType;
import com.onurbcd.cli.enums.DocumentType;
import com.onurbcd.cli.enums.PaymentType;
import com.onurbcd.cli.enums.ReferenceType;
import com.onurbcd.cli.enums.SourceType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves what {@code V12__harden_integrity_constraints.sql} promises: the rules are enforced by the database itself,
 * not only by Bean Validation, and the enum-backed CHECKs stay in sync with the Java enums.
 */
class HardenedIntegrityMigrationIT extends AbstractRepositoryIT {

    private static final Pattern LITERAL = Pattern.compile("'([A-Z_]+)'::character varying");
    private static final BigDecimal AMOUNT = new BigDecimal("10.0000");

    private static final String UPDATE_BALANCE_COLUMN = "update balance set %s = ?";
    private static final String UPDATE_BILL_COLUMN = "update bill set %s = ?";

    /**
     * A minimal, valid object graph that individual tests then break in exactly one place.
     */
    private record Graph(int dayId, UUID sourceId, UUID categoryId, UUID billTypeId, UUID budgetId) {
    }

    private Graph graph() {
        var dayId = fixtures.day(LocalDate.of(2025, 3, 10));
        var sourceId = fixtures.source(fixtures.incomeSource("salary", true), "wallet", SourceType.USABLE, AMOUNT);
        var categoryId = fixtures.category("food", null, 1, true);
        var billTypeId = fixtures.billType("market", categoryId, "food/market");
        var budgetId = fixtures.budget(billTypeId, "groceries", 2025, 3, 1, AMOUNT, false);

        return new Graph(dayId, sourceId, categoryId, billTypeId, budgetId);
    }

    private UUID bill(Graph g, UUID budgetId) {
        return fixtures.bill(budgetId, g.billTypeId(), g.dayId(), g.dayId(), false);
    }

    private UUID balance(Graph g, int sequence) {
        return fixtures.balance(g.dayId(), g.sourceId(), g.categoryId(), sequence, BalanceType.INCOME, AMOUNT);
    }

    private UUID secondBudget(Graph g) {
        return fixtures.budget(g.billTypeId(), "water", 2025, 3, 2, AMOUNT, false);
    }

    /**
     * Asserts that the statement is rejected by the database and that the constraint named by the server is the
     * expected one.
     */
    private static void assertRejectedBy(String constraint, Runnable statement) {
        assertThatThrownBy(statement::run)
                .isInstanceOf(DataAccessException.class)
                .rootCause()
                .isInstanceOfSatisfying(PSQLException.class, e ->
                {
                    assertThat(e.getServerErrorMessage()).isNotNull();
                    assertThat(e.getServerErrorMessage().getConstraint()).isEqualTo(constraint);
                });
    }

    private String constraintDefinition(String constraint) {
        return jdbc.queryForObject("select pg_get_constraintdef(oid) from pg_constraint where conname = ?",
                String.class, constraint);
    }

    private static Set<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).collect(Collectors.toSet());
    }

    static Stream<Arguments> enumChecks() {
        return Stream.of(
                Arguments.of("ck_balance_balance_type", names(BalanceType.values())),
                Arguments.of("ck_balance_payment_type", names(PaymentType.values())),
                Arguments.of("ck_source_source_type", names(SourceType.values())),
                Arguments.of("ck_source_currency_type", names(CurrencyType.values())),
                Arguments.of("ck_bill_document_type", names(DocumentType.values())),
                Arguments.of("ck_bill_reference_type", names(ReferenceType.values())));
    }

    @ParameterizedTest(name = "{0} lists exactly the enum constants")
    @MethodSource("enumChecks")
    void givenEnumBackedCheck_whenReadDefinition_shouldListExactlyTheEnumConstants(String constraint,
            Set<String> expected) {

        var listed = LITERAL.matcher(constraintDefinition(constraint)).results()
                .map(m -> m.group(1)).toList();

        assertThat(listed).hasSameSizeAs(expected).containsExactlyInAnyOrderElementsOf(expected);
    }

    static Stream<Arguments> enumColumns() {
        return Stream.of(
                Arguments.of("ck_balance_balance_type", "balance", "balance_type"),
                Arguments.of("ck_balance_payment_type", "balance", "payment_type"),
                Arguments.of("ck_source_source_type", "source", "source_type"),
                Arguments.of("ck_source_currency_type", "source", "currency_type"),
                Arguments.of("ck_bill_document_type", "bill", "document_type"),
                Arguments.of("ck_bill_reference_type", "bill", "reference_type"));
    }

    @ParameterizedTest(name = "{0} rejects a value that is not an enum constant")
    @MethodSource("enumColumns")
    void givenEnumBackedCheck_whenWriteUnknownValue_shouldBeRejected(String constraint, String table, String column) {
        var g = graph();
        balance(g, 1);
        bill(g, g.budgetId());
        var sql = "update %s set %s = ?".formatted(table, column);

        assertRejectedBy(constraint, () -> jdbc.update(sql, "X"));
    }

    @Test
    void givenCategoryLevelZero_whenInsert_shouldBeRejected() {
        assertRejectedBy("ck_category_level", () -> fixtures.category("zero", null, 0, true));
    }

    @Test
    void givenCategoryParentItself_whenUpdate_shouldBeRejected() {
        var id = fixtures.category("loop", null, 1, true);

        assertRejectedBy("ck_category_parent_not_self",
                () -> jdbc.update("update category set parent_id = id where id = ?", id));
    }

    @Test
    void givenBalanceSequenceZero_whenInsert_shouldBeRejected() {
        var g = graph();

        assertRejectedBy("ck_balance_sequence", () -> balance(g, 0));
    }

    @Test
    void givenBudgetAmountZero_whenInsert_shouldBeRejected() {
        var g = graph();

        assertRejectedBy("ck_budget_amount",
                () -> fixtures.budget(g.billTypeId(), "free", 2025, 4, 1, BigDecimal.ZERO, false));
    }

    @Test
    void givenBillValueZero_whenUpdate_shouldBeRejected() {
        var g = graph();
        bill(g, g.budgetId());

        assertRejectedBy("ck_bill_value", () -> jdbc.update(UPDATE_BILL_COLUMN.formatted("value"), BigDecimal.ZERO));
    }

    @Test
    void givenBillInstallmentZero_whenUpdate_shouldBeRejected() {
        var g = graph();
        bill(g, g.budgetId());

        assertRejectedBy("ck_bill_installment", () -> jdbc.update(UPDATE_BILL_COLUMN.formatted("installment"), 0));
    }

    @Test
    void givenBillWithoutInstallment_whenUpdateOtherColumn_shouldBeAccepted() {
        var g = graph();
        bill(g, g.budgetId());

        var updated = jdbc.update(UPDATE_BILL_COLUMN.formatted("installment"), (Object) null);

        assertThat(updated).isEqualTo(1);
    }

    @Test
    void givenNegativeDocumentSize_whenInsert_shouldBeRejected() {
        assertRejectedBy("ck_document_size", () -> jdbc.update(
                "insert into document (id, name, path, mime_type, size, hash) values (?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), "doc", "/docs/doc", "application/pdf", -1L, "hash"));
    }

    @Test
    void givenEmptyDocument_whenInsert_shouldBeAccepted() {
        var inserted = jdbc.update(
                "insert into document (id, name, path, mime_type, size, hash) values (?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), "doc", "/docs/doc", "application/pdf", 0L, "hash");

        assertThat(inserted).isEqualTo(1);
    }

    static Stream<Arguments> dayColumnsOutOfRange() {
        return Stream.of(
                Arguments.of("calendar_quarter", 5), Arguments.of("calendar_month", 13),
                Arguments.of("calendar_week_in_year", 55), Arguments.of("calendar_week_in_month", 7),
                Arguments.of("calendar_day_in_year", 367), Arguments.of("calendar_day_in_week", 8),
                Arguments.of("calendar_day_in_month", 32), Arguments.of("calendar_day_in_month", 0));
    }

    @ParameterizedTest(name = "{0} = {1} is rejected")
    @MethodSource("dayColumnsOutOfRange")
    void givenDayFieldOutOfRange_whenUpdate_shouldBeRejected(String column, int value) {
        fixtures.day(LocalDate.of(2025, 3, 10));

        assertRejectedBy("ck_day_calendar_ranges",
                () -> jdbc.update("update day set %s = ?".formatted(column), value));
    }

    @Test
    void givenSameBillDocumentInTwoBills_whenLink_shouldBeRejected() {
        var g = graph();
        var document = fixtures.document("bill-doc");
        var first = bill(g, g.budgetId());
        var second = bill(g, secondBudget(g));
        fixtures.withBillExtras(first, null, null, document, null, null);

        assertRejectedBy("uc_bill_bill_document_id",
                () -> fixtures.withBillExtras(second, null, null, document, null, null));
    }

    @Test
    void givenSameReceiptInTwoBills_whenLink_shouldBeRejected() {
        var g = graph();
        var document = fixtures.document("receipt");
        var first = bill(g, g.budgetId());
        var second = bill(g, secondBudget(g));
        fixtures.withBillExtras(first, null, null, null, document, null);

        assertRejectedBy("uc_bill_receipt_id",
                () -> fixtures.withBillExtras(second, null, null, null, document, null));
    }

    @Test
    void givenSameBalanceInTwoBills_whenLink_shouldBeRejected() {
        var g = graph();
        var balanceId = balance(g, 1);
        var first = bill(g, g.budgetId());
        var second = bill(g, secondBudget(g));
        fixtures.withBillExtras(first, null, null, null, null, balanceId);

        assertRejectedBy("uc_bill_balance_id",
                () -> fixtures.withBillExtras(second, null, null, null, null, balanceId));
    }

    @Test
    void givenSeveralBillsWithoutDocumentsOrBalance_whenInsert_shouldBeAccepted() {
        var g = graph();

        bill(g, g.budgetId());
        bill(g, secondBudget(g));

        assertThat(jdbc.queryForObject("select count(*) from bill", Integer.class)).isEqualTo(2);
    }

    static Stream<Arguments> notNullColumns() {
        var audit = Stream.of("category", "income_source", "source", "balance", "bill")
                .flatMap(table -> Stream.of("created_date", "last_modified_date")
                        .map(column -> Arguments.of(table, column)));

        return Stream.concat(audit, Stream.of(Arguments.of("balance", "payment_type")));
    }

    @ParameterizedTest(name = "{0}.{1} is NOT NULL")
    @MethodSource("notNullColumns")
    void givenColumn_whenReadMetadata_shouldBeNotNullable(String table, String column) {
        var nullable = jdbc.queryForObject("""
                select is_nullable from information_schema.columns
                 where table_schema = 'public' and table_name = ? and column_name = ?""",
                String.class, table, column);

        assertThat(nullable).isEqualTo("NO");
    }

    @Test
    void givenNullPaymentType_whenInsertBalance_shouldBeRejected() {
        var g = graph();
        balance(g, 1);

        assertThatThrownBy(() -> jdbc.update(UPDATE_BALANCE_COLUMN.formatted("payment_type"), (Object) null))
                .rootCause().isInstanceOfSatisfying(PSQLException.class,
                        e -> assertThat(e.getSQLState()).isEqualTo("23502"));
    }

    static Stream<Arguments> columnLengths() {
        return Stream.of(Arguments.of("document", "mime_type", 100), Arguments.of("document", "hash", 32));
    }

    @ParameterizedTest(name = "{0}.{1} is varchar({2})")
    @MethodSource("columnLengths")
    void givenColumn_whenReadMetadata_shouldHaveTheEntityLength(String table, String column, int length) {
        var actual = jdbc.queryForObject("""
                select character_maximum_length from information_schema.columns
                 where table_schema = 'public' and table_name = ? and column_name = ?""",
                Integer.class, table, column);

        assertThat(actual).isEqualTo(length);
    }

    @Test
    void givenMigratedSchema_whenListIndexes_shouldContainTheForeignKeyIndexes() {
        var expected = List.of("idx_category_parent_id", "idx_bill_type_category_id", "idx_budget_bill_type_id",
                "idx_source_income_source_id", "idx_balance_day_id", "idx_balance_source_id",
                "idx_balance_category_id", "idx_bill_bill_type_id", "idx_bill_reference_day_id",
                "idx_bill_document_date_id", "idx_bill_due_date_id", "idx_bill_payment_date_id");

        var actual = jdbc.queryForList("select indexname from pg_indexes where schemaname = 'public'", String.class);

        assertThat(actual).containsAll(expected);
    }
}
