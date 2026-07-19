package com.backend.dashboard.bloqueio.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BloqueioListResponse {

	private List<BloqueioItem> items;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class BloqueioItem {
		private String telefone;
		private String instancia;
	}
}
