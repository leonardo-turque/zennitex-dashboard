package com.backend.dashboard.bloqueio.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrazilianPhonePairTest {

	@Test
	void expand_withoutNine_generatesPairWithNine() {
		List<Long> pair = BrazilianPhonePair.expandToStoredNumbers("554184036057");

		assertThat(pair).containsExactly(5541984036057L, 554184036057L);
	}

	@Test
	void expand_withNine_generatesPairWithoutNine() {
		List<Long> pair = BrazilianPhonePair.expandToStoredNumbers("+55 41 98403-6057");

		assertThat(pair).containsExactly(5541984036057L, 554184036057L);
	}

	@Test
	void expand_nonBrazil_returnsSingle() {
		List<Long> pair = BrazilianPhonePair.expandToStoredNumbers("+12125551234");

		assertThat(pair).containsExactly(12125551234L);
	}

	@Test
	void displayNumber_prefersWithNine() {
		assertThat(BrazilianPhonePair.displayNumber(554184036057L)).isEqualTo(5541984036057L);
		assertThat(BrazilianPhonePair.displayNumber(5541984036057L)).isEqualTo(5541984036057L);
	}

	@Test
	void expand_empty_throws() {
		assertThatThrownBy(() -> BrazilianPhonePair.expandToStoredNumbers("   "))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
