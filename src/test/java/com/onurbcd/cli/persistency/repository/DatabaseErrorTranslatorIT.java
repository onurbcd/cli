package com.onurbcd.cli.persistency.repository;

import com.onurbcd.cli.exception.DatabaseErrorTranslator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static com.onurbcd.cli.enums.SourceType.USABLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Provokes real constraint violations on PostgreSQL and checks the exact message the user would read. It lives in the
 * repository package to reuse the fixtures and the database slice.
 */
@DisplayName("DatabaseErrorTranslator against PostgreSQL")
class DatabaseErrorTranslatorIT extends AbstractRepositoryIT {

    private static final String SECRET_VALUE = "Top-Secret-Name";

    private final DatabaseErrorTranslator translator = new DatabaseErrorTranslator();

    private void assertMessage(String sql, String expected) {
        assertThatThrownBy(() -> {
            em.createNativeQuery(sql).executeUpdate();
            em.flush();
        }).satisfies(error -> {
            var translated = translator.translate(error);

            assertThat(translated).isPresent();
            assertThat(translated.get().getMessage()).isEqualTo(expected)
                    .doesNotContain(SECRET_VALUE).doesNotContain("constraint").doesNotContain("Key (");
        });
    }

    @Test
    void givenDuplicateName_whenInsert_shouldSayThatItAlreadyExists() {
        fixtures.incomeSource(SECRET_VALUE, true);

        assertMessage("insert into income_source (id, name, active, created_date, last_modified_date) values ('" + UUID.randomUUID() + "', '"
                + SECRET_VALUE + "', true, now(), now())",
                "Could not create the income source: an income source with this name already exists");
    }

    @Test
    void givenNameOfAnotherRow_whenUpdate_shouldSayThatItAlreadyExists() {
        fixtures.incomeSource(SECRET_VALUE, true);
        var other = fixtures.incomeSource("Other", true);

        assertMessage("update income_source set name = '" + SECRET_VALUE + "' where id = '" + other + "'",
                "Could not update the income source: an income source with this name already exists");
    }

    @Test
    void givenReferencedRow_whenDelete_shouldSayThatItIsStillUsed() {
        var incomeSource = fixtures.incomeSource(SECRET_VALUE, true);
        fixtures.source(incomeSource, "Wallet", USABLE, BigDecimal.ONE);

        assertMessage("delete from income_source where id = '" + incomeSource + "'",
                "Could not delete the income source: it is still used as the income source of source records");
    }

    @Test
    void givenMissingReference_whenInsert_shouldSayThatTheReferencedRowDoesNotExist() {
        assertMessage("insert into source (id, name, active, created_date, last_modified_date, income_source_id, source_type,"
                        + " currency_type, balance)"
                        + " values ('" + UUID.randomUUID() + "', '" + SECRET_VALUE + "', true, now(), now(), '" + UUID.randomUUID()
                        + "', 'USABLE', 'DIGITAL', 1)",
                "Could not create the source: the income source it refers to does not exist");
    }

    @Test
    void givenCategoryWithChild_whenDelete_shouldTellTheSelfReferenceApart() {
        var parent = fixtures.category("Parent", null, 1, false);
        fixtures.category("Child", parent, 2, true);

        assertMessage("delete from category where id = '" + parent + "'",
                "Could not delete the category: it is still used as the parent category of category records");
    }

    @Test
    void givenOutOfRangeMonth_whenUpdate_shouldExplainTheRange() {
        var category = fixtures.category("Category", null, 1, true);
        var billType = fixtures.billType("Type", category, "Category");
        var budget = fixtures.budget(billType, "Rent", 2026, 1, 1, BigDecimal.TEN, false);

        assertMessage("update budget set ref_month = 13 where id = '" + budget + "'",
                "Could not update the budget: the reference month must be between 1 and 12");
    }

    @Test
    void givenMissingMandatoryColumn_whenInsert_shouldNameTheField() {
        var incomeSource = fixtures.incomeSource("Salary", true);

        assertMessage("insert into source (id, name, active, created_date, last_modified_date, income_source_id) values ('" + UUID.randomUUID()
                        + "', '" + SECRET_VALUE + "', true, now(), now(), '" + incomeSource + "')",
                "Could not create the source: the field 'source type' is mandatory");
    }

    @Test
    void givenValueLongerThanTheColumn_whenInsert_shouldReportTheLimit() {
        assertMessage("insert into income_source (id, name, active, created_date, last_modified_date) values ('" + UUID.randomUUID() + "', '"
                        + SECRET_VALUE.repeat(10) + "', true, now(), now())",
                "Could not create the record: a value is longer than the allowed 50 characters");
    }
}
