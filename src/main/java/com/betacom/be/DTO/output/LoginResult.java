package com.betacom.be.DTO.output;

public record LoginResult(LoginDTO loginDTO, String refreshToken) {
}