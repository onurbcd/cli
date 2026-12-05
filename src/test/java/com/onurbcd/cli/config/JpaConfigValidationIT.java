package com.onurbcd.cli.config;

import com.onurbcd.cli.PostgresContainerConfig;
import com.onurbcd.cli.config.property.AdminProperties;
import com.onurbcd.cli.persistency.entity.Day;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves that, when Hibernate validates an entity on persist, the constraint validators are created by Spring and
 * receive the {@code Clock} ({@code MaxYearValidator}) and {@link AdminProperties} ({@code MinYearValidator}) beans.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresContainerConfig.class, JpaConfig.class, ClockConfig.class})
@EnableConfigurationProperties(AdminProperties.class)
@TestPropertySource(properties = "admin.min-year=2000")
class JpaConfigValidationIT {

    private static final short MIN_YEAR = 2000;

    @Autowired
    private EntityManager em;

    @Autowired
    private Clock clock;

    @Test
    @DisplayName("a day within the configured year range is persisted")
    void givenYearInRange_whenPersist_shouldInsertRow() {
        var date = LocalDate.now(clock).withDayOfYear(1);

        em.persist(day(date, (short) date.getYear()));
        em.flush();

        var count = em.createQuery("select count(d) from Day d where d.calendarYear = :year", Long.class)
                .setParameter("year", (short) date.getYear())
                .getSingleResult();
        assertThat(count).isOne();
    }

    @Test
    @DisplayName("the lowest allowed year is accepted")
    void givenMinYear_whenPersist_shouldInsertRow() {
        em.persist(day(LocalDate.of(MIN_YEAR, 1, 1), MIN_YEAR));

        em.flush();

        assertThat(em.find(Day.class, 20_000_101)).isNotNull();
    }

    @Test
    @DisplayName("a year below the configured minimum is rejected using AdminProperties")
    void givenYearBelowMin_whenPersist_shouldThrowWithMinYearMessage() {
        var day = day(LocalDate.of(MIN_YEAR - 1, 12, 31), (short) (MIN_YEAR - 1));

        assertThatThrownBy(() -> persistAndFlush(day))
                .isInstanceOfSatisfying(ConstraintViolationException.class,
                        e -> assertThat(messages(e)).containsExactly("The year cannot be less than " + MIN_YEAR));
    }

    @Test
    @DisplayName("a year after the current one is rejected using the Clock")
    void givenYearAfterCurrent_whenPersist_shouldThrowWithMaxYearMessage() {
        var next = LocalDate.now(clock).getYear() + 1;
        var day = day(LocalDate.of(next, 1, 1), (short) next);

        assertThatThrownBy(() -> persistAndFlush(day))
                .isInstanceOfSatisfying(ConstraintViolationException.class,
                        e -> assertThat(messages(e))
                                .containsExactly("The year cannot be greater than " + LocalDate.now(clock).getYear()));
    }

    private void persistAndFlush(Day day) {
        em.persist(day);
        em.flush();
    }

    private static Set<String> messages(ConstraintViolationException e) {
        return e.getConstraintViolations().stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
    }

    private static Day day(LocalDate date, short year) {
        var day = new Day(date.getYear() * 10_000 + date.getMonthValue() * 100 + date.getDayOfMonth());
        day.setCalendarDate(date);
        day.setCalendarYear(year);
        day.setCalendarQuarter((short) 1);
        day.setCalendarMonth((short) date.getMonthValue());
        day.setCalendarMonthName(date.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        day.setCalendarWeekInYear((short) 1);
        day.setCalendarWeekInMonth((short) 1);
        day.setCalendarDayInYear((short) date.getDayOfYear());
        day.setCalendarDayInWeek((short) date.getDayOfWeek().getValue());
        day.setCalendarDayInMonth((short) date.getDayOfMonth());
        day.setCalendarWeekdayName(date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        return day;
    }
}
