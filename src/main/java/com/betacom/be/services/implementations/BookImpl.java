package com.betacom.be.services.implementations;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.betacom.be.DTO.input.BookReq;
import com.betacom.be.DTO.output.BookDTO;
import com.betacom.be.enums.BookFormat;
import com.betacom.be.enums.BooksStatus;
import com.betacom.be.enums.UserRole;
import com.betacom.be.models.Book;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IAuthorRepository;
import com.betacom.be.repositories.IBookRepository;
import com.betacom.be.repositories.IUserRepository;
import com.betacom.be.services.interfaces.IBookServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class BookImpl implements IBookServices{
	private final IBookRepository bookRep;
	private final IUserRepository userRep;
	private final IAuthorRepository AuthorRep;
	
	@Transactional
	@Override
	public BookDTO create(BookReq req, Long userId) {
		
		return null;
	}
	@Transactional
	@Override
	public BookDTO update(BookReq req, Long userId) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public BookDTO submit(Long bookId, Long userId) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public void delete(Long bookId, Long userId) {
		// TODO Auto-generated method stub
		
	}
	@Transactional
	@Override
	public BookDTO uploadCover(Long bookId, MultipartFile file, Long userId) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public BookDTO uploadContent(Long bookId, MultipartFile file, Long userId) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public BookDTO withdraw(Long bookId, Long userId) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public BookDTO approve(Long bookId) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public BookDTO reject(Long bookId, String reason) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public BookDTO getById(Long bookId, Long userId) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public Page<BookDTO> listMine(Long userId, Pageable pageable) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public Page<BookDTO> listPending(Pageable pageable) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public Page<BookDTO> listForAdmin(BooksStatus status, BookFormat format, String q, Pageable pageable) {
		// TODO Auto-generated method stub
		return null;
	}
	@Transactional
	@Override
	public BookDTO updateStock(Long bookId, int copies) {
		// TODO Auto-generated method stub
		return null;
	}
}
