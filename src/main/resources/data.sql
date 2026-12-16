-- =====================================================================
-- Dati iniziali. Spring esegue questo file a OGNI avvio, dopo che
-- Hibernate ha creato/aggiornato le tabelle.
-- Regola: ogni blocco inserisce SOLO se la tabella e' ancora vuota
--   (WHERE NOT EXISTS ...), cosi' non sovrascrive e non fa ricomparire
--   quello che l'admin ha modificato o cancellato dall'applicazione.
-- Apostrofo dentro una stringa SQL: si raddoppia ('' = ').
-- =====================================================================


-- ---------------------------------------------------------------------
-- Lingue
-- ---------------------------------------------------------------------
INSERT INTO languages (lang)
SELECT v.lang
FROM (VALUES
	('Italiano'),
	('Inglese'),
	('Francese'),
	('Spagnolo'),
	('Tedesco')
) AS v(lang)
WHERE NOT EXISTS (SELECT 1 FROM languages);


-- ---------------------------------------------------------------------
-- Categorie
-- ---------------------------------------------------------------------
INSERT INTO categories (name)
SELECT v.name
FROM (VALUES
	('Narrativa'),
	('Saggistica'),
	('Ragazzi'),
	('Fumetti'),
	('Manuali')
) AS v(name)
WHERE NOT EXISTS (SELECT 1 FROM categories);


-- ---------------------------------------------------------------------
-- Generi
-- ---------------------------------------------------------------------
INSERT INTO genres (name)
SELECT v.name
FROM (VALUES
	('Avventura'),
	('Biografia'),
	('Fantascienza'),
	('Fantasy'),
	('Giallo'),
	('Horror'),
	('Romantico'),
	('Storico'),
	('Thriller')
) AS v(name)
WHERE NOT EXISTS (SELECT 1 FROM genres);


-- ---------------------------------------------------------------------
-- Utente amministratore (solo se non esiste nessun ADMIN)
-- username: admin   password: Admin123!   (solo per sviluppo)
-- password_hash = BCrypt di "Admin123!"
-- ---------------------------------------------------------------------
INSERT INTO users (username, email, password_hash, first_name, last_name, role, status, created_at)
SELECT 'admin', 'admin@libreria.local',
       '$2a$10$NZ34AvUn2ATD/1bNlZzNCeTCf756pR7KtkPp5D7IWTOD8/CH.Iv7W',
       'Admin', 'Libreria', 'ADMIN', 'ACTIVE', now()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE role = 'ADMIN');