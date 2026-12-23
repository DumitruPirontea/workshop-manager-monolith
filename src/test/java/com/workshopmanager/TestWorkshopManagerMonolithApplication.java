package com.workshopmanager;

import org.springframework.boot.SpringApplication;

public class TestWorkshopManagerMonolithApplication {

    public static void main(String[] args) {
        SpringApplication.from(WorkshopManagerMonolithApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
