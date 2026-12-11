package com.betacom.be.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.betacom.be.models.Category;

public interface ICategoryRepository extends JpaRepository<Category, Long>{

}
