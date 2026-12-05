package com.onurbcd.cli.enums;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DbOperationTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "insert into category (id) values (?)|INSERT",
            "  INSERT into category (id) values (?)|INSERT",
            "update category set name = ?|UPDATE",
            "UPDATE category set name = ?|UPDATE",
            "delete from category where id = ?|DELETE",
            "\tDeLeTe from category|DELETE"
    })
    void givenWriteStatement_whenOf_shouldReturnItsOperation(String sql, DbOperation expected) {
        assertThat(DbOperation.of(sql)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "select 1", "merge into category"})
    void givenNullOrNonWriteStatement_whenOf_shouldReturnUnknown(String sql) {
        assertThat(DbOperation.of(sql)).isEqualTo(DbOperation.UNKNOWN);
    }

    @Test
    void givenEachOperation_whenGetVerb_shouldReturnTheMessageVerb() {
        assertThat(DbOperation.INSERT.getVerb()).isEqualTo("create");
        assertThat(DbOperation.UPDATE.getVerb()).isEqualTo("update");
        assertThat(DbOperation.DELETE.getVerb()).isEqualTo("delete");
        assertThat(DbOperation.UNKNOWN.getVerb()).isEqualTo("save");
    }
}
