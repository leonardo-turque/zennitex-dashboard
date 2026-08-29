package com.backend.dashboard.common;

import org.springframework.util.StringUtils;

/**
 * Forma canônica de instância: primeira letra maiúscula, restante minúsculo.
 * Ex.: {@code ClIcArS} → {@code Clicars}
 */
public final class InstanciaNormalizer {

	private InstanciaNormalizer() {
	}

	public static String canonicalize(String raw) {
		if (!StringUtils.hasText(raw)) {
			return "";
		}
		String trimmed = raw.trim();
		if (trimmed.isEmpty()) {
			return "";
		}
		String lower = trimmed.toLowerCase();
		return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
	}
}
