package com.evolvia.backend.adaptive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ProviderQuotaUsageId implements Serializable {

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_code", nullable = false, length = 32)
    private ProviderCode providerCode;

    @Column(name = "window_date", nullable = false)
    private LocalDate windowDate;
}
