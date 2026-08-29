package com.backend.dashboard.rastreio.tracking;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Detecta a transportadora a partir do código, espelhando as regras do Melhor Rastreio.
 */
public final class MelhorRastreioCarrierMatcher {

	private MelhorRastreioCarrierMatcher() {
	}

	record CarrierRule(String slug, Pattern pattern) {
	}

	private static final List<CarrierRule> RULES = List.of(
			new CarrierRule("correios", Pattern.compile("^((?!ME)[A-Z]){2}\\d{9}[A-Z]{2}$")),
			new CarrierRule("loggi", Pattern.compile("^LGI-[A-Z]{2}\\w{9}[A-Z]{2}")),
			new CarrierRule("buslog", Pattern.compile("(^BUS-[0-9]{8}$)|(^\\d{8}$)")),
			new CarrierRule("jadlog", Pattern.compile("^(1008|18\\d\\d)\\d{10}$|^(?!957)\\d{9,13}$")),
			new CarrierRule("azul", Pattern.compile("(^[A-Z]{3}-[A-Z]{2}[0-9]{8}$)|(^9[0-9]{7}$)|(^7[0-9]{1}[0-9]{1}[0-9]{5}$)")),
			new CarrierRule("latam", Pattern.compile("(^66[0-9]{6,12}$)|(^65[0-9]{6,12}$)|(^95[0-9]{6,12}$)|(^97[0-9]{6,12}$)")),
			new CarrierRule("melhorenvio", Pattern.compile("^[ME]{2}.{9,}[A-Z]{2}$")),
			new CarrierRule("jet", Pattern.compile("^888[0-9]{12}$")),
			new CarrierRule("totalexpress", Pattern.compile("^TX.*", Pattern.CASE_INSENSITIVE))
	);

	public static List<String> carriersFromCode(String rawCode) {
		String code = normalize(rawCode);
		if (!StringUtils.hasText(code)) {
			return List.of();
		}
		List<String> matches = new ArrayList<>();
		for (CarrierRule rule : RULES) {
			if (rule.pattern().matcher(code).matches()) {
				matches.add(rule.slug());
			}
		}
		return matches;
	}

	public static String primaryCarrier(String rawCode) {
		List<String> matches = carriersFromCode(rawCode);
		return matches.isEmpty() ? null : matches.getFirst();
	}

	public static String publicUrl(String rawCode) {
		String code = normalize(rawCode);
		String carrier = primaryCarrier(code);
		if (!StringUtils.hasText(carrier)) {
			return "https://www.melhorrastreio.com.br/rastreio/" + code;
		}
		return "https://melhorrastreio.com.br/app/" + carrier + "/" + code;
	}

	public static String normalize(String raw) {
		return raw == null ? "" : raw.trim().toUpperCase();
	}
}
