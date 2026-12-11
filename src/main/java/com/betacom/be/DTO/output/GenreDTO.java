package com.betacom.be.DTO.output;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Genere come lo vede il client. Usato da solo (elenco dei generi)
 * e dentro BookDTO.genres.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenreDTO {
	private Long id;
	private String name;
}