package com.onurbcd.cli;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.ApplicationListener;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.io.Console;
import java.util.Optional;
import java.util.TimeZone;

@SpringBootApplication(scanBasePackages = "com.onurbcd.cli")
@EnableJpaRepositories(basePackages = "com.onurbcd.cli.persistency.repository")
@EntityScan(basePackages = "com.onurbcd.cli.persistency.entity")
public class CliApp {

    @PostConstruct
    void started() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    static void main(String[] args) {
        // Without a terminal (piped or redirected output) there is no console, so no counter is shown.
        var counter = Optional.ofNullable(System.console()).map(Console::writer).map(StartupCounter::new);
        counter.ifPresent(StartupCounter::start);

        var app = new SpringApplication(CliApp.class);
        // ApplicationStartedEvent fires after the context is ready and before the shell runner takes over the console.
        app.addListeners((ApplicationListener<ApplicationStartedEvent>) _ -> counter.ifPresent(StartupCounter::stop));
        app.run(args);
    }
}
