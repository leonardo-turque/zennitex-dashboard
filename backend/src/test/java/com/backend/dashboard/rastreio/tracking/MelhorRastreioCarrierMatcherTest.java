package com.backend.dashboard.rastreio.tracking;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MelhorRastreioCarrierMatcherTest {

	@Test
	void detectsCorreiosCode() {
		assertThat(MelhorRastreioCarrierMatcher.carriersFromCode("AD707622508BR"))
				.contains("correios");
	}

	@Test
	void detectsBuslog() {
		assertThat(MelhorRastreioCarrierMatcher.primaryCarrier("BUS-33637823"))
				.isEqualTo("buslog");
	}
}
