package com.backend.dashboard.bloqueio.service;

import com.backend.dashboard.bloqueio.dto.BloqueioListResponse;
import com.backend.dashboard.bloqueio.dto.BloqueioListResponse.BloqueioItem;
import com.backend.dashboard.bloqueio.repository.BloqueioRepository;
import com.backend.dashboard.bloqueio.util.BrazilianPhonePair;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class BloqueioService {

	private final BloqueioRepository bloqueioRepository;

	@Transactional(readOnly = true)
	public BloqueioListResponse listByInstancia(String instancia) {
		List<Long> raw = bloqueioRepository.findTelefonesByInstancia(instancia);

		// Agrupa pelo "sem 9" (chave estável) e exibe só a variante com 9.
		Map<Long, Long> displayByKey = new LinkedHashMap<>();
		for (Long telefone : raw) {
			if (telefone == null) {
				continue;
			}
			List<Long> pair = BrazilianPhonePair.pairForDelete(telefone);
			if (pair.size() == 2) {
				displayByKey.put(pair.get(1), pair.get(0)); // key=sem9, value=com9
			} else {
				displayByKey.putIfAbsent(pair.getFirst(), pair.getFirst());
			}
		}

		List<BloqueioItem> items = new ArrayList<>();
		for (Long telefone : displayByKey.values()) {
			items.add(BloqueioItem.builder()
					.telefone(Long.toString(telefone))
					.instancia(instancia)
					.build());
		}

		return BloqueioListResponse.builder().items(items).build();
	}

	@Transactional
	public BloqueioListResponse create(String instancia, String rawTelefone) {
		if (!StringUtils.hasText(rawTelefone)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telefone é obrigatório");
		}

		List<Long> numbers;
		try {
			numbers = BrazilianPhonePair.expandToStoredNumbers(rawTelefone);
		} catch (RuntimeException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telefone inválido");
		}

		if (bloqueioRepository.existsAny(instancia, numbers)) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Já existe bloqueio para este telefone nesta instância"
			);
		}

		for (Long telefone : numbers) {
			bloqueioRepository.insert(instancia, telefone, true);
			log.info("Bloqueio criado instancia={} telefone={}", instancia, telefone);
		}

		return listByInstancia(instancia);
	}

	@Transactional
	public void deletePair(String instancia, String rawTelefone) {
		if (!StringUtils.hasText(rawTelefone)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telefone é obrigatório");
		}

		List<Long> pair;
		try {
			String digits = BrazilianPhonePair.digitsOnly(rawTelefone);
			pair = BrazilianPhonePair.pairForDelete(Long.parseLong(digits));
		} catch (RuntimeException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telefone inválido");
		}

		int deleted = bloqueioRepository.deleteByInstanciaAndTelefones(instancia, pair);
		if (deleted == 0) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bloqueio não encontrado");
		}

		log.info("Bloqueio removido instancia={} telefones={} rows={}", instancia, pair, deleted);
	}
}
