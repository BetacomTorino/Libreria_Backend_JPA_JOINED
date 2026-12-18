package com.betacom.be.services.interfaces;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface IUploadServices {
	
	public String saveCover(MultipartFile file);

	public Resource getCover(String filename);

	public void deleteCover(String filename);
}
