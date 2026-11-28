package com.shuklaji.backend.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "quartz.scheduler")
public class QuartzSchedulerProperties {
    private String cron;
}
