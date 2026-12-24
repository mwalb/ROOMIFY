package com.ROOMIFY.Roomify;

import com.ROOMIFY.Roomify.repository.RoomRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.r2dbc.R2dbcAutoConfiguration;
import org.springframework.boot.autoconfigure.r2dbc.R2dbcTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication(exclude = {
        R2dbcAutoConfiguration.class,
        R2dbcTransactionManagerAutoConfiguration.class
})
public class RoomifyApplication {

    private static final Logger log = LoggerFactory.getLogger(RoomifyApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(RoomifyApplication.class, args);
    }

    @Bean
    public CommandLineRunner initData(RoomRepository roomRepository) {
        return args -> {
            try {
                log.debug("Running startup cleanup for orphaned rooms");
                roomRepository.deleteRoomsWithNoOwner();
                log.info("Startup cleanup complete");
            } catch (Exception e) {
                log.error("Startup cleanup failed: {}", e.getMessage(), e);
            }
        };
    }
}
