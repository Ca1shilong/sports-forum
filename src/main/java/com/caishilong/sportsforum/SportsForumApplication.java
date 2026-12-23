package com.caishilong.sportsforum;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import java.awt.Desktop;
import java.net.URI;

@SpringBootApplication
public class SportsForumApplication {
    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(SportsForumApplication.class, args);
        boolean autoOpen = context.getEnvironment()
            .getProperty("sportsforum.auto-open-browser", Boolean.class, false);
        if (autoOpen) {
            openBrowser(context);
        }
    }

    private static void openBrowser(ConfigurableApplicationContext context) {
        try {
            if (Desktop.isDesktopSupported()) {
                String port = context.getEnvironment().getProperty("server.port", "8080");
                Desktop.getDesktop().browse(new URI("http://localhost:" + port));
            }
        } catch (Exception ex) {
            System.err.println("请手动访问 http://localhost:8080，原因：" + ex.getMessage());
        }
    }
}
