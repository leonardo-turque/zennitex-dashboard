package com.backend.dashboard.auth.service;

import com.backend.dashboard.auth.dto.AuthRequestDTO;
import com.backend.dashboard.auth.dto.AuthResponseDTO;
import com.backend.dashboard.auth.dto.GoogleAuthRequestDTO;

public interface AuthService {

	AuthResponseDTO loginManual(AuthRequestDTO request);

	AuthResponseDTO loginGoogle(GoogleAuthRequestDTO request);
}
