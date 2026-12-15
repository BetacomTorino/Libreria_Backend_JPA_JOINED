package com.betacom.be.services.interfaces;

import com.betacom.be.DTO.input.LoginReq;
import com.betacom.be.DTO.input.UserReq;
import com.betacom.be.DTO.output.LoginDTO;
import com.betacom.be.DTO.output.LoginResult;
import com.betacom.be.DTO.output.UserDTO;

public interface IAuthServices {
	UserDTO register(UserReq req);
	LoginResult login(LoginReq req);
	LoginDTO refresh(String refreshToken);
	UserDTO me(Long userId);
}