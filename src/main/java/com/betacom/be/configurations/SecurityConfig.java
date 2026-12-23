package com.betacom.be.configurations;

import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.betacom.be.enums.UserStatus;
import com.betacom.be.exceptions.SecurityErrorHandler;

import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import com.betacom.be.models.User;
import com.betacom.be.repositories.IUserRepository;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	@Value("${cors.allowed-origins:http://localhost:4200,http://localhost:5173}")
	private List<String> allowedOrigins;

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			JwtAuthenticationConverter jwtAuthenticationConverter,
			@Qualifier("jwtDecoder") JwtDecoder jwtDecoder,
			SecurityErrorHandler securityErrorHandler) throws Exception {

		return http
				.csrf(csrf -> csrf.disable())
				.cors(Customizer.withDefaults())
				.sessionManagement(session ->
						session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
				)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/auth/me").authenticated()
						.requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
						.requestMatchers("/api/auth/**").permitAll()
						.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
						.requestMatchers(HttpMethod.GET,
								"/api/books/**",
								"/api/authors/**",
								"/api/categories/**",
								"/api/genres/**",
								"/api/languages/**",
								"/api/reviews/**",
								"/api/images/covers/**"
						).permitAll()
						.requestMatchers("/api/admin/**").hasRole("ADMIN")
						.requestMatchers("/api/author/**").hasAnyRole("AUTHOR", "ADMIN")
						.anyRequest().hasAnyRole("USER", "AUTHOR", "ADMIN")
				)
				.oauth2ResourceServer(oauth2 -> oauth2
						.authenticationEntryPoint(securityErrorHandler)
						.accessDeniedHandler(securityErrorHandler)
						.jwt(jwt -> jwt
								.decoder(jwtDecoder)
								.jwtAuthenticationConverter(jwtAuthenticationConverter)
						))
				.build();
	}

	/**
	 * RF-AUTH-6: stato e ruolo si leggono dal database a ogni richiesta, non dal token.
	 * Cosi' disattivazione, eliminazione e cambio di ruolo valgono subito.
	 */
	@Bean
	public JwtAuthenticationConverter jwtAuthenticationConverter(IUserRepository userRepo) {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			Long userId = jwt.getClaim("userId");
			User user = (userId == null) ? null : userRepo.findById(userId).orElse(null);

			// account inesistente o eliminato: il token non vale piu' -> 401
			if (user == null || user.getStatus() == UserStatus.DELETED) {
				throw new InvalidBearerTokenException("account eliminato o inesistente");
			}
			// disattivato: puo' solo leggere il proprio profilo
			if (user.getStatus() == UserStatus.DISABLED) {
				return List.of(new SimpleGrantedAuthority("ROLE_DISABLED"));
			}
			return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
		});

		return converter;
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(allowedOrigins);
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Range"));
		config.setExposedHeaders(List.of("Content-Disposition", "Content-Length", "Accept-Ranges", "Content-Range"));
		config.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

	@Bean
	public AuthenticationManager authenticationManager(
			AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}