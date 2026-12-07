package com.evolvia.backend.competency.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.competency")
public class CompetencyProperties {

    public enum CareerMatchSource {
        LATEST_ELIGIBLE,
        LONGITUDINAL_MEASURED
    }

    private String algorithmVersion = "EVOLVIA_LONGITUDINAL_V1";
    private CareerMatchSource careerMatchSource = CareerMatchSource.LATEST_ELIGIBLE;
    private boolean backfillOnStartup = true;
    private BigDecimal roadmapMeaningfulChangePoints = BigDecimal.valueOf(5.0);
}
