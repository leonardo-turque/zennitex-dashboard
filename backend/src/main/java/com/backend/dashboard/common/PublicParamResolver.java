package com.backend.dashboard.common;

import org.springframework.util.StringUtils;

/**
 * Resolve parâmetros públicos aceitando aliases e body JSON (n8n HTTP Tool / AI Agent).
 */
public final class PublicParamResolver {

	private static final java.util.regex.Pattern UNRESOLVED_PLACEHOLDER = java.util.regex.Pattern.compile(
			"(?i)\\$fromAI|\\{\\{\\s*\\$|\\{\\$fromAI"
	);

	private PublicParamResolver() {
	}

	public static String firstNonBlank(String... values) {
		if (values == null) {
			return null;
		}
		for (String value : values) {
			if (StringUtils.hasText(value)) {
				return value.trim();
			}
		}
		return null;
	}

	public static boolean looksUnresolvedPlaceholder(String raw) {
		return StringUtils.hasText(raw) && UNRESOLVED_PLACEHOLDER.matcher(raw).find();
	}

	public static String requireResolved(String raw, String fieldName) {
		if (!StringUtils.hasText(raw)) {
			return null;
		}
		String trimmed = raw.trim();
		if (looksUnresolvedPlaceholder(trimmed)) {
			throw new org.springframework.web.server.ResponseStatusException(
					org.springframework.http.HttpStatus.BAD_REQUEST,
					fieldName + " parece ser um placeholder não resolvido do n8n ($fromAI). "
							+ "No AI Agent Tool, use expressão dinâmica — não cole {$fromAI(...)} como texto fixo. "
							+ "Valor recebido: '" + truncate(trimmed) + "'"
			);
		}
		return trimmed;
	}

	private static String truncate(String raw) {
		return raw.length() > 80 ? raw.substring(0, 80) + "…" : raw;
	}
}
