package com.betacom.be.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class Address {
	@Column(
			name = "street", 
			length = 255
			)
    private String street;

    @Column(
    		name = "city", 
    		length = 100
    		)
    private String city;

    @Column(
    		name = "zip_code", 
    		length = 5
    		)
    private String zipCode;

    @Column(
    		name = "province", 
    		columnDefinition = "CHAR(2)", 
    		length = 2
    		)
    private String province;
}
