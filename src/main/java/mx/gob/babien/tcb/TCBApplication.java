package mx.gob.babien.tcb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableRetry
@EnableScheduling
public class TCBApplication {

    public static void main(String[] args) {
        SpringApplication.run(TCBApplication.class, args);
    }
}
