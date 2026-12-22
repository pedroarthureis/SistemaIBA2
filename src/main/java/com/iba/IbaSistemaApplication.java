package com.iba;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import io.github.cdimascio.dotenv.Dotenv;
import java.util.List;

@SpringBootApplication
public class IbaSistemaApplication {
    public static void main(String[] args) {
        Dotenv env = Dotenv.configure().ignoreIfMissing().load();
        for (String key : List.of("DB_USER", "DB_PASSWORD", "DB_URL", "IBA_ADMIN_USER",
                "IBA_ADMIN_PASSWORD", "IBA_PUBLIC_ORIGIN")) {
            String value = env.get(key);
            if (value != null && System.getProperty(key) == null) System.setProperty(key, value);
        }
        SpringApplication.run(IbaSistemaApplication.class, args);
    }
}
