package com.backend.dashboard.bloqueio.util;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Normaliza telefones e gera o par BR (com / sem 9 adicional após o DDD).
 */
public final class BrazilianPhonePair {

	private static final String BR_COUNTRY = "55";

	private BrazilianPhonePair() {
	}

	/**
	 * Retorna 1 número (não-BR) ou 2 variantes BR (com 9 e sem 9), já só dígitos.
	 */
	public static List<Long> expandToStoredNumbers(String rawInput) {
		String digits = digitsOnly(rawInput);
		if (digits.isEmpty()) {
			throw new IllegalArgumentException("Telefone inválido");
		}

		if (!digits.startsWith(BR_COUNTRY) || digits.length() < 12) {
			return List.of(Long.parseLong(digits));
		}

		String national = digits.substring(2); // after 55
		if (national.length() < 10 || national.length() > 11) {
			return List.of(Long.parseLong(digits));
		}

		String area = national.substring(0, 2);
		String local = national.substring(2);

		String withoutNine;
		String withNine;

		if (local.length() == 9 && local.charAt(0) == '9') {
			withNine = BR_COUNTRY + area + local;
			withoutNine = BR_COUNTRY + area + local.substring(1);
		} else if (local.length() == 8) {
			withoutNine = BR_COUNTRY + area + local;
			withNine = BR_COUNTRY + area + "9" + local;
		} else {
			return List.of(Long.parseLong(digits));
		}

		Set<Long> unique = new LinkedHashSet<>();
		unique.add(Long.parseLong(withNine));
		unique.add(Long.parseLong(withoutNine));
		return List.copyOf(unique);
	}

	/**
	 * Preferência de exibição: variante com 9 (se for número BR móvel típico).
	 */
	public static long displayNumber(long telefone) {
		String digits = Long.toString(telefone);
		if (!digits.startsWith(BR_COUNTRY) || digits.length() < 12) {
			return telefone;
		}

		List<Long> pair = expandToStoredNumbers(digits);
		if (pair.size() == 1) {
			return pair.getFirst();
		}

		// pair[0] is withNine by construction in expandToStoredNumbers
		return pair.getFirst();
	}

	/**
	 * Par a excluir a partir de qualquer variante (com ou sem 9).
	 */
	public static List<Long> pairForDelete(long telefone) {
		return expandToStoredNumbers(Long.toString(telefone));
	}

	public static String digitsOnly(String raw) {
		if (raw == null) {
			return "";
		}
		String trimmed = raw.trim();
		if (trimmed.startsWith("+")) {
			trimmed = trimmed.substring(1);
		}
		return trimmed.replaceAll("\\D", "");
	}

	public static boolean isBrazilianMobilePairCandidate(String digits) {
		if (!digits.startsWith(BR_COUNTRY)) {
			return false;
		}
		String national = digits.substring(2);
		if (national.length() == 10) {
			return true;
		}
		return national.length() == 11 && national.charAt(2) == '9';
	}
}
