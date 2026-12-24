package com.pulseorder.dev;

import com.pulseorder.PulseOrderApplication;
import org.springframework.boot.SpringApplication;

/** FOR YOUR OWN MACHINE ONLY. Started by ./gradlew dev. This folder is never part of the packaged application. */
public class DevServer {
    public static void main(String[] args) {
        var app = new SpringApplication(PulseOrderApplication.class);
        app.setAdditionalProfiles("dev");
        app.run(args);
    }
}
