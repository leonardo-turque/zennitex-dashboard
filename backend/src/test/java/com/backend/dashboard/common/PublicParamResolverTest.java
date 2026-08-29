package com.backend.dashboard.common;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PublicParamResolverTest {

	@Test
	void firstNonBlankPicksFirst() {
		assertThat(PublicParamResolver.firstNonBlank(null, " ", "abc", "def")).isEqualTo("abc");
	}

	@Test
	void requireResolvedDetectsFromAi() {
		assertThatThrownBy(() -> PublicParamResolver.requireResolved(
				"{$fromAI('codigo', 'código de rastreio', 'string')}",
				"codigo"
		)).isInstanceOf(ResponseStatusException.class)
				.hasMessageContaining("placeholder");
	}
}
