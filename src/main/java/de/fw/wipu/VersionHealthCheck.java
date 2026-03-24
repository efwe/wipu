package de.fw.wipu;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Liveness;

@Liveness
@ApplicationScoped
public class VersionHealthCheck implements HealthCheck {

    @ConfigProperty(name = "wipu.version")
    String version;

    @Override
    public HealthCheckResponse call() {
        return HealthCheckResponse.named("Version")
                .up()
                .withData("version", version)
                .build();
    }
}
