package com.backend.dashboard.common;

import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normaliza CPF vindo de n8n / IA (string, number, notação científica, máscara).
 */
public final class CpfNormalizer {

	private static final Pattern UNRESOLVED_PLACEHOLDER = Pattern.compile(
			"(?i)\\$fromAI|\\{\\{\\s*\\$|\\{\\$fromAI|\\$\\(\\s*['\"]cpf"
	);

	private CpfNormalizer() {
	}

	public static boolean looksUnresolvedPlaceholder(String raw) {
		return StringUtils.hasText(raw) && UNRESOLVED_PLACEHOLDER.matcher(raw).find();
	}

	/**
	 * @return 11 dígitos, ou string vazia se inválido
	 */
	public static String normalize(String raw) {
		if (!StringUtils.hasText(raw)) {
			return "";
		}
		String trimmed = raw.trim();
		if (looksUnresolvedPlaceholder(trimmed)) {
			return "";
		}

		String digits = digitsOnly(trimmed);
		if (digits.length() == 11) {
			return digits;
		}

		// n8n / JSON number → notação científica (ex.: 1.2699794937e10)
		String lower = trimmed.toLowerCase(Locale.ROOT).replace(',', '.');
		if (lower.contains("e") && lower.matches("[+-]?\\d+(\\.\\d+)?e[+-]?\\d+")) {
			try {
				digits = String.format(Locale.ROOT, "%.0f", Double.parseDouble(lower));
				digits = digitsOnly(digits);
			} catch (NumberFormatException ignored) {
				// keep previous digits
			}
		}

		if (digits.length() > 11) {
			digits = digits.substring(digits.length() - 11);
		}
		return digits.length() == 11 ? digits : "";
	}

	public static String digitsOnly(String raw) {
		return raw == null ? "" : raw.replaceAll("\\D", "");
	}
}
