package com.onurbcd.cli.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DbConstraintTest {

    @Nested
    @DisplayName("find")
    class Find {

        @Test
        void givenKnownName_whenFind_shouldReturnTheConstraint() {
            assertThat(DbConstraint.find("uc_category_name")).contains(DbConstraint.UC_CATEGORY_NAME);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "uc_unknown", "UC_CATEGORY_NAME"})
        void givenNullOrUnknownName_whenFind_shouldReturnEmpty(String name) {
            assertThat(DbConstraint.find(name)).isEmpty();
        }
    }

    @Nested
    @DisplayName("tableLabel")
    class TableLabel {

        @ParameterizedTest
        @ValueSource(strings = {"balance", "bill", "budget", "category", "day", "document", "secret", "source"})
        void givenSingleWordTable_whenLabel_shouldKeepTheName(String table) {
            assertThat(DbConstraint.tableLabel(table)).isEqualTo(table);
        }

        @Test
        void givenCompositeTable_whenLabel_shouldUseSpaces() {
            assertThat(DbConstraint.tableLabel("bill_type")).isEqualTo("bill type");
            assertThat(DbConstraint.tableLabel("income_source")).isEqualTo("income source");
            assertThat(DbConstraint.tableLabel("balance_document")).isEqualTo("balance document");
        }

        @Test
        void givenUnlistedTable_whenLabel_shouldReplaceUnderscores() {
            assertThat(DbConstraint.tableLabel("some_new_table")).isEqualTo("some new table");
        }
    }

    @Nested
    @DisplayName("catalog entries")
    class Entries {

        @ParameterizedTest
        @EnumSource(DbConstraint.class)
        void givenAnyEntry_whenRead_shouldBeConsistentWithItsKind(DbConstraint constraint) {
            assertThat(DbConstraint.find(constraint.getConstraintName())).contains(constraint);
            assertThat(constraint.getTable()).isNotBlank();
            assertThat(constraint.getColumns()).isNotBlank();
            assertThat(constraint.getDescription()).isNotBlank();

            if (constraint.getKind() == ConstraintKind.FOREIGN_KEY) {
                assertThat(constraint.getReferencedTable()).isNotBlank();
            } else {
                assertThat(constraint.getReferencedTable()).isNull();
            }
        }
    }
}
