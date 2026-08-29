package com.backend.dashboard.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CpfNormalizerTest {

	@Test
	void acceptsMaskedAndPlain() {
		assertThat(CpfNormalizer.normalize("12699794937")).isEqualTo("12699794937");
		assertThat(CpfNormalizer.normalize("126.997.949-37")).isEqualTo("12699794937");
		assertThat(CpfNormalizer.normalize(" 12699794937 ")).isEqualTo("12699794937");
	}

	@Test
	void acceptsScientificNotationFromN8nNumber() {
		assertThat(CpfNormalizer.normalize("1.2699794937e10")).isEqualTo("12699794937");
		assertThat(CpfNormalizer.normalize("1,2699794937e10")).isEqualTo("12699794937");
	}

	@Test
	void rejectsUnresolvedFromAiPlaceholder() {
		String placeholder = "{$fromAI('cpf', 'CPF do cliente só com 11 dígitos', 'string')}";
		assertThat(CpfNormalizer.looksUnresolvedPlaceholder(placeholder)).isTrue();
		assertThat(CpfNormalizer.normalize(placeholder)).isEmpty();
	}

	@Test
	void rejectsGarbage() {
		assertThat(CpfNormalizer.normalize("abc")).isEmpty();
		assertThat(CpfNormalizer.normalize("123")).isEmpty();
		assertThat(CpfNormalizer.normalize(null)).isEmpty();
	}
}
