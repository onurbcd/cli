package com.onurbcd.cli.enums;

import com.onurbcd.cli.PostgresContainerConfig;
import com.onurbcd.cli.config.JpaConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the {@link DbConstraint} catalog against the schema that the Flyway migrations really build: a migration that
 * adds, renames or drops a constraint without updating the catalog fails here.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresContainerConfig.class, JpaConfig.class})
class DbConstraintCatalogIT {

    private static final String SCHEMA_CONSTRAINTS = """
            select c.conname as name,
                   c.contype as type,
                   c.conrelid::regclass::text as tbl,
                   coalesce(nullif(c.confrelid, 0)::regclass::text, '') as referenced,
                   (select string_agg(a.attname, ', ' order by k.ord)
                      from unnest(c.conkey) with ordinality as k(attnum, ord)
                      join pg_attribute a on a.attrelid = c.conrelid and a.attnum = k.attnum) as columns
              from pg_constraint c
             where c.connamespace = 'public'::regnamespace
               and c.conrelid::regclass::text <> 'flyway_schema_history'""";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void givenMigratedSchema_whenListConstraints_shouldMatchTheCatalogExactly() {
        var schema = jdbc.queryForList(SCHEMA_CONSTRAINTS).stream().collect(Collectors.toMap(
                row -> (String) row.get("name"), DbConstraintCatalogIT::describe));

        var catalog = Arrays.stream(DbConstraint.values()).collect(Collectors.toMap(
                DbConstraint::getConstraintName, DbConstraintCatalogIT::describe));

        assertThat(catalog).containsExactlyInAnyOrderEntriesOf(schema);
    }

    private static String describe(Map<String, Object> row) {
        return String.join("|", kind((String) row.get("type")), (String) row.get("tbl"),
                (String) row.get("referenced"), (String) row.get("columns"));
    }

    private static String describe(DbConstraint constraint) {
        var referenced = constraint.getReferencedTable() == null ? "" : constraint.getReferencedTable();
        return String.join("|", constraint.getKind().name(), constraint.getTable(), referenced,
                constraint.getColumns());
    }

    private static String kind(String type) {
        return switch (type) {
            case "p" -> ConstraintKind.PRIMARY_KEY.name();
            case "u" -> ConstraintKind.UNIQUE.name();
            case "c" -> ConstraintKind.CHECK.name();
            case "f" -> ConstraintKind.FOREIGN_KEY.name();
            default -> "UNSUPPORTED " + type;
        };
    }
}
