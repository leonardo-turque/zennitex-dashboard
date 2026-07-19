package com.backend.dashboard.rastreio.tracking;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MelhorRastreioCarrierMatcherTest {

	@Test
	void detectsCorreiosLoggiAndBuslog() {
		assertThat(MelhorRastreioCarrierMatcher.primaryCarrier("AP180277138BR")).isEqualTo("correios");
		assertThat(MelhorRastreioCarrierMatcher.primaryCarrier("LGI-ME262ARTRN0BR")).isEqualTo("loggi");
		assertThat(MelhorRastreioCarrierMatcher.primaryCarrier("BUS-33637823")).isEqualTo("buslog");
	}

	@Test
	void buildsPublicUrl() {
		assertThat(MelhorRastreioCarrierMatcher.publicUrl("AP180277138BR"))
				.isEqualTo("https://melhorrastreio.com.br/app/correios/AP180277138BR");
		assertThat(MelhorRastreioCarrierMatcher.publicUrl("LGI-ME262ARTRN0BR"))
				.isEqualTo("https://melhorrastreio.com.br/app/loggi/LGI-ME262ARTRN0BR");
	}
}
