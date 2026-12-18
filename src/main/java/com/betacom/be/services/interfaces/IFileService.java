package com.betacom.be.services.interfaces;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.enums.BookFormat;

public interface IFileService {
	
	String saveFile(MultipartFile file, BookFormat type);

    Resource loadFile(String filePath);

    void deleteFile(String filePath);
}
