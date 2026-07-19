package com.backend.dashboard.bloqueio.repository;

import java.util.Collection;
import java.util.List;

public interface BloqueioRepository {

	List<Long> findTelefonesByInstancia(String instancia);

	boolean existsAny(String instancia, Collection<Long> telefones);

	void insert(String instancia, long telefone, boolean atendente);

	int deleteByInstanciaAndTelefones(String instancia, Collection<Long> telefones);
}
