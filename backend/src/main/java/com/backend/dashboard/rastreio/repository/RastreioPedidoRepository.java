package com.backend.dashboard.rastreio.repository;

import com.backend.dashboard.rastreio.model.RastreioPedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RastreioPedidoRepository extends JpaRepository<RastreioPedido, UUID> {

	List<RastreioPedido> findByInstanciaOrderByCreatedAtDesc(String instancia);

	List<RastreioPedido> findByInstanciaAndCpfOrderByCreatedAtDesc(String instancia, String cpf);

	Optional<RastreioPedido> findByShareToken(String shareToken);

	Optional<RastreioPedido> findByIdAndInstancia(UUID id, String instancia);

	boolean existsByInstanciaAndCodigoRastreio(String instancia, String codigoRastreio);
}
