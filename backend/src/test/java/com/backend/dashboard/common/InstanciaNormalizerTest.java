package com.backend.dashboard.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InstanciaNormalizerTest {

	@Test
	void capitalizesFirstLowerRest() {
		assertThat(InstanciaNormalizer.canonicalize("ClIcArS")).isEqualTo("Clicars");
		assertThat(InstanciaNormalizer.canonicalize("clicars")).isEqualTo("Clicars");
		assertThat(InstanciaNormalizer.canonicalize("CLICARS")).isEqualTo("Clicars");
		assertThat(InstanciaNormalizer.canonicalize("  zennitex ")).isEqualTo("Zennitex");
	}

	@Test
	void emptySafe() {
		assertThat(InstanciaNormalizer.canonicalize(null)).isEmpty();
		assertThat(InstanciaNormalizer.canonicalize("   ")).isEmpty();
	}
}
