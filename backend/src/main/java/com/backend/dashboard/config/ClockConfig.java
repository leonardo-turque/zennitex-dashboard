package com.backend.dashboard.config;

import com.backend.dashboard.dashboard.service.DashboardService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

	@Bean
	public Clock clock() {
		return Clock.system(DashboardService.ZONE);
	}
}
