package com.applicationdesk.config;

import com.applicationdesk.ApplicationDeskApplication;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * Restarts the Spring context inside the same JVM, so a storage switch takes effect without the user going back to the
 * terminal. The old context is closed (connections and the H2 file released, web server stopped), then the application
 * starts again with the same arguments and re-reads the storage choice. Only used in local mode.
 */
@Component
public class ServiceRestarter {

    private final ConfigurableApplicationContext context;
    private final ApplicationArguments args;

    public ServiceRestarter(ConfigurableApplicationContext context, ApplicationArguments args) {
        this.context = context;
        this.args = args;
    }

    /** Returns at once; the restart happens on its own (non-daemon) thread after the HTTP answer has been sent. */
    public void restartSoon() {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(500); // let the response reach the browser
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            context.close();
            SpringApplication.run(ApplicationDeskApplication.class, args.getSourceArgs());
        }, "appdesk-restart");
        t.setDaemon(false);
        t.start();
    }
}
