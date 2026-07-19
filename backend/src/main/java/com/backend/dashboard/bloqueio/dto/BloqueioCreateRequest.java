package com.backend.dashboard.bloqueio.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BloqueioCreateRequest {

	/** Telefone em E.164 ou apenas dígitos (ex.: +5541999999999 ou 5541999999999). */
	private String telefone;
}
