package com.backend.dashboard.bloqueio.service;

import com.backend.dashboard.bloqueio.dto.BloqueioListResponse;
import com.backend.dashboard.bloqueio.repository.BloqueioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BloqueioServiceTest {

	@Mock
	private BloqueioRepository bloqueioRepository;

	@InjectMocks
	private BloqueioService bloqueioService;

	@Test
	void listByInstancia_dedupesAndPrefersWithNine() {
		when(bloqueioRepository.findTelefonesByInstancia("Clicars"))
				.thenReturn(List.of(554184036057L, 5541984036057L, 554184036057L));

		BloqueioListResponse response = bloqueioService.listByInstancia("Clicars");

		assertThat(response.getItems()).hasSize(1);
		assertThat(response.getItems().getFirst().getTelefone()).isEqualTo("5541984036057");
	}

	@Test
	void create_insertsBothVariants() {
		when(bloqueioRepository.existsAny(eq("Clicars"), anyCollection())).thenReturn(false);
		when(bloqueioRepository.findTelefonesByInstancia("Clicars"))
				.thenReturn(List.of(5541984036057L, 554184036057L));

		bloqueioService.create("Clicars", "554184036057");

		ArgumentCaptor<Long> telefoneCaptor = ArgumentCaptor.forClass(Long.class);
		verify(bloqueioRepository, times(2))
				.insert(eq("Clicars"), telefoneCaptor.capture(), eq(true));
		assertThat(telefoneCaptor.getAllValues())
				.containsExactly(5541984036057L, 554184036057L);
	}

	@Test
	void create_conflictWhenExists() {
		when(bloqueioRepository.existsAny(eq("Clicars"), anyCollection())).thenReturn(true);

		assertThatThrownBy(() -> bloqueioService.create("Clicars", "554184036057"))
				.isInstanceOf(ResponseStatusException.class);

		verify(bloqueioRepository, never()).insert(any(), any(Long.class), anyBoolean());
	}

	@Test
	void deletePair_deletesBothVariants() {
		when(bloqueioRepository.deleteByInstanciaAndTelefones(eq("Clicars"), anyCollection()))
				.thenReturn(2);

		bloqueioService.deletePair("Clicars", "5541984036057");

		@SuppressWarnings("unchecked")
		ArgumentCaptor<java.util.Collection<Long>> captor = ArgumentCaptor.forClass(java.util.Collection.class);
		verify(bloqueioRepository).deleteByInstanciaAndTelefones(eq("Clicars"), captor.capture());
		assertThat(captor.getValue()).containsExactlyInAnyOrder(5541984036057L, 554184036057L);
	}
}
