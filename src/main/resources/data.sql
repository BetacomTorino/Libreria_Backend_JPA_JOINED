-- ============================================================================
-- SEED DI SVILUPPO - LIBRERIA ONLINE
-- DBMS: PostgreSQL
--
-- ATTENZIONE:
--   1) Eseguire su un database/schema di sviluppo, preferibilmente vuoto.
--   2) Lo script presume che le tabelle e i vincoli siano già stati creati.
--   3) Aggiornamento richiesto dall'ultima revisione:
--          languages(id, lang)
--          books.language_id -> languages.id
--      Il campo language contiene il nome italiano completo della lingua.
--   4) Password di prova comune a tutti gli account: password
--      password_hash contiene un hash BCrypt valido (non password in chiaro).
--   5) I file_path digitali puntano a file completi gratuiti verificati
--      (EPUB Project Gutenberg o M4B LibriVox/Internet Archive).
--   6) I cover_path sono percorsi relativi in uploads/covers.
--      Eseguire download_covers.py prima di avviare il frontend.
--   7) Gli ISBN dei record digitali sono identificativi FITTIZI di test:
--      hanno formato ISBN-13 e cifra di controllo corretta, ma non sono
--      assegnati ufficialmente alle opere/registrazioni.
--
-- Le righe coprono ruoli/stati account, richieste autore, formati e stati libro,
-- carrello, ordini, noleggi, rinnovo, recensioni e conversazioni.
-- ============================================================================

DO $$
BEGIN
    -- Il seed parte solo su un database vuoto
    IF EXISTS (SELECT 1 FROM users) THEN
        RETURN;
    END IF;

-- ---------------------------------------------------------------------------
-- 1. LINGUE
-- ---------------------------------------------------------------------------
INSERT INTO languages (id, lang) OVERRIDING SYSTEM VALUE VALUES
    (1, 'Italiano'),
    (2, 'Inglese'),
    (3, 'Francese'),
    (4, 'Spagnolo'),
    (5, 'Tedesco'),
    (6, 'Giapponese'),
    (7, 'Latino'),
    (8, 'Greco antico'),
    (9, 'Portoghese')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 2. UTENTI
-- ---------------------------------------------------------------------------
-- BCrypt di "password": hash distinti, ciascuno con salt casuale (cost 10). Account dimostrativi: non usare credenziali reali.
INSERT INTO users (
    id, username, email, password_hash, first_name, last_name, phone,
    photo_path, street, city, zip_code, province, role, status, created_at
) OVERRIDING SYSTEM VALUE VALUES
    (1, 'admin', 'admin@libreria.test',
     '$2a$10$CFtjn1Dw5Aurxyn9x2Q98.KHrLv69G5RA045oGhvbkSpeaCZKGM2a',
     'Amministratore', 'Sistema', '0110000001', NULL,
     'Via Roma 1', 'Torino', '10121', 'TO', 'ADMIN', 'ACTIVE',
     TIMESTAMPTZ '2026-01-10 09:00:00+01'),

    (2, 'anna.rossi', 'anna.rossi@libreria.test',
     '$2a$10$f860TMPRgrhsuTNLYsPH1OQ4MMTyhO6ZESvgOe2P9vIUpDIIERwrO',
     'Anna', 'Rossi', '3330000002', NULL,
     'Via Po 12', 'Torino', '10124', 'TO', 'USER', 'ACTIVE',
     TIMESTAMPTZ '2026-02-01 10:15:00+01'),

    (3, 'marco.verdi', 'marco.verdi@libreria.test',
     '$2a$10$oWbBwuODJJ0yqpEVkfPEcOjHxA2vEpDcXp4s7I8ira0yW14oLjxj.',
     'Marco', 'Verdi', '3330000003', NULL,
     'Corso Francia 45', 'Torino', '10138', 'TO', 'USER', 'ACTIVE',
     TIMESTAMPTZ '2026-02-03 11:20:00+01'),

    (4, 'sara.conti', 'sara.conti@libreria.test',
     '$2a$10$1U4FM0lcykK.X1qA2fgByezKB53gaLs4DymhNnHWo1716kFHm4/nu',
     'Sara', 'Conti', '3330000004', NULL,
     'Via Nizza 20', 'Torino', '10126', 'TO', 'USER', 'ACTIVE',
     TIMESTAMPTZ '2026-03-15 12:00:00+01'),

    (5, 'elena.autrice', 'elena.autrice@libreria.test',
     '$2a$10$J1LmUdDCH4MHLhoEbCRpTuuju7w8gNarmnf7mStXBS9j4vurCpwOq',
     'Elena', 'Neri', '3330000005', NULL,
     'Via Dante 8', 'Milano', '20121', 'MI', 'AUTHOR', 'ACTIVE',
     TIMESTAMPTZ '2026-03-20 09:30:00+01'),

    (6, 'luca.scrittore', 'luca.scrittore@libreria.test',
     '$2a$10$Wo.o77huCL51KlPbz7sBm.RyoDUPLKreTT8245X9KUpAbr6.XdgEq',
     'Luca', 'Ferri', '3330000006', NULL,
     'Via Garibaldi 18', 'Bologna', '40121', 'BO', 'AUTHOR', 'ACTIVE',
     TIMESTAMPTZ '2026-04-02 14:10:00+02'),

    (7, 'paolo.disattivato', 'paolo@libreria.test',
     '$2a$10$dTK02ODE3fAVM7G67WPXNubotn5z.vJo0uJbbkExrQfJcg6Bi2.Dm',
     'Paolo', 'Neri', '3330000007', NULL,
     'Via Milano 7', 'Novara', '28100', 'NO', 'USER', 'DISABLED',
     TIMESTAMPTZ '2026-04-05 08:00:00+02'),

    (8, 'deleted_8', 'deleted_8@example.invalid',
     '!ACCOUNT_DELETED!',
     'Utente', 'Anonimizzato', NULL, NULL,
     NULL, NULL, NULL, NULL, 'USER', 'DELETED',
     TIMESTAMPTZ '2026-04-07 08:00:00+02'),

    (9, 'giulia.richiedente', 'giulia@libreria.test',
     '$2a$10$widIPeVNt/15YCLWpCsnm.l7w42/FyNCBNW9p1YJrOKm5Eq7xfLD.',
     'Giulia', 'Serra', '3330000009', NULL,
     'Via Cavour 9', 'Asti', '14100', 'AT', 'USER', 'ACTIVE',
     TIMESTAMPTZ '2026-05-01 16:00:00+02'),

    (10, 'davide.rifiutato', 'davide@libreria.test',
     '$2a$10$ipTGiWEHMUDTaQdmpFbj9ud06WCumVeKglf4M0KgxQeROOBVr8NpS',
     'Davide', 'Gallo', '3330000010', NULL,
     'Via Verdi 10', 'Genova', '16121', 'GE', 'USER', 'ACTIVE',
     TIMESTAMPTZ '2026-05-03 10:00:00+02')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 3. SCHEDE AUTORE
-- ---------------------------------------------------------------------------
-- Gli autori 1 e 2 sono collegati rispettivamente agli account 5 e 6.
-- Gli altri sono autori senza account, come previsto per i classici.
INSERT INTO authors (
    id, first_name, last_name, biography, photo_path, user_id
) OVERRIDING SYSTEM VALUE VALUES
    (1, 'Elena', 'Neri',
     'Autrice emergente. Scrive narrativa contemporanea e racconti.',
     'authors/elena-neri.jpg', 5),
    (2, 'Luca', 'Ferri',
     'Scrittore e divulgatore, si occupa di tecnologia e narrativa.',
     'authors/luca-ferri.jpg', 6),
    (3, 'Umberto', 'Eco',
     'Scrittore, filosofo e semiologo italiano.', NULL, NULL),
    (4, 'George', 'Orwell',
     'Scrittore e giornalista britannico.', NULL, NULL),
    (5, 'Antoine', 'de Saint-Exupéry',
     'Scrittore e aviatore francese.', NULL, NULL),
    (6, 'Italo', 'Calvino',
     'Scrittore e intellettuale italiano.', NULL, NULL),
    (7, 'Mary', 'Shelley',
     'Scrittrice britannica, autrice di romanzi gotici.', NULL, NULL),
    (8, 'Agatha', 'Christie',
     'Scrittrice britannica di romanzi gialli.', NULL, NULL),
    (9, 'Frank', 'Herbert',
     'Scrittore statunitense di fantascienza.', NULL, NULL),
    (10, 'Isabel', 'Allende',
     'Scrittrice cilena.', NULL, NULL),
    (11, 'Lewis', 'Carroll',
     'Scrittore e matematico inglese, autore di Alice''s Adventures in Wonderland.', NULL, NULL),
    (12, 'Arthur Conan', 'Doyle',
     'Scrittore britannico, creatore del detective Sherlock Holmes.', NULL, NULL),
    (13, 'H. G.', 'Wells',
     'Scrittore inglese, tra i pionieri della narrativa fantascientifica.', NULL, NULL),
    (14, 'Jane', 'Austen',
     'Scrittrice inglese, autrice di romanzi sulla società britannica del XIX secolo.', NULL, NULL),
    (15, 'Bram', 'Stoker',
     'Scrittore irlandese, autore del romanzo Dracula.', NULL, NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 4. RICHIESTE PER DIVENTARE AUTORE
-- ---------------------------------------------------------------------------
INSERT INTO author_requests (
    id, user_id, claimed_author_id, biography, status,
    rejection_reason, created_at, decided_at
) OVERRIDING SYSTEM VALUE VALUES
    (1, 5, 1,
     'Scrivo narrativa contemporanea e desidero pubblicare i miei libri.',
     'APPROVED', NULL,
     TIMESTAMPTZ '2026-03-18 10:00:00+01',
     TIMESTAMPTZ '2026-03-20 09:00:00+01'),
    (2, 9, NULL,
     'Vorrei pubblicare racconti e romanzi brevi. Non possiedo ancora una scheda autore.',
     'PENDING', NULL,
     TIMESTAMPTZ '2026-12-10 10:00:00+01', NULL),
    (3, 10, 8,
     'Ritengo di essere la persona titolare della scheda indicata.',
     'REJECTED',
     'Non è stato possibile verificare la corrispondenza con la scheda autore indicata.',
     TIMESTAMPTZ '2026-05-10 10:00:00+02',
     TIMESTAMPTZ '2026-05-15 15:30:00+02')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 5. CATEGORIE E GENERI
-- ---------------------------------------------------------------------------
INSERT INTO categories (id, name) OVERRIDING SYSTEM VALUE VALUES
    (1, 'Narrativa'),
    (2, 'Fantascienza'),
    (3, 'Giallo'),
    (4, 'Saggistica'),
    (5, 'Informatica'),
    (6, 'Bambini e ragazzi'),
    (7, 'Storia')
ON CONFLICT DO NOTHING;

INSERT INTO genres (id, name) OVERRIDING SYSTEM VALUE VALUES
    (1, 'Romanzo'),
    (2, 'Giallo'),
    (3, 'Distopia'),
    (4, 'Fantascienza'),
    (5, 'Classico'),
    (6, 'Narrativa contemporanea'),
    (7, 'Formazione'),
    (8, 'Informatica'),
    (9, 'Avventura'),
    (10, 'Filosofia'),
    (11, 'Storico'),
    (12, 'Horror'),
    (13, 'Poesia'),
    (14, 'Biografia')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 6. LIBRI
-- ---------------------------------------------------------------------------
-- PHYSICAL: page_count + available_copies; file_path e duration_minutes NULL.
-- EBOOK: page_count; available_copies e duration_minutes NULL.
-- AUDIOBOOK: duration_minutes; page_count e available_copies NULL.
-- file_path: URL diretti a file completi gratuiti (EPUB/TXT/M4B); cover_path:
-- percorsi relativi in uploads/covers, scaricabili con download_covers.py.
-- Gli ISBN dei record digitali sono fittizi e servono soltanto a soddisfare il vincolo DB.
-- Per gli EBOOK page_count indica l'edizione cartacea di riferimento: l'EPUB
-- non ha paginazione fissa. Per gli AUDIOBOOK duration_minutes è arrotondato
-- al minuto intero a partire dalla durata dichiarata da LibriVox.
-- rejection_reason valorizzato esclusivamente per REJECTED.
INSERT INTO books (
    id, isbn, title, description, format, language_id, publisher,
    publication_date, purchase_price, rental_price, cover_path, status,
    rejection_reason, created_at, category_id, page_count,
    duration_minutes, available_copies, file_path
) OVERRIDING SYSTEM VALUE VALUES
    (1, '9788804668238', 'Il nome della rosa',
     'Romanzo storico e investigativo ambientato in un monastero medievale.',
     'PHYSICAL', 1, 'Bompiani', DATE '1980-09-01', 18.90, 3.60,
     'covers/il-nome-della-rosa.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-01 09:00:00+02', 1, 512, NULL, 5, NULL),

    (2, '9788809000001', '1984',
     'Romanzo distopico ambientato in una società sottoposta a sorveglianza totale.',
     'EBOOK', 2, 'Secker & Warburg', DATE '1949-06-08', 9.90, 2.90,
     'covers/1984.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-02 09:00:00+02', 2, 328, NULL, NULL,
     'https://gutenberg.net.au/ebooks01/0100021.txt'),

    (3, '9788809000018', 'Alice''s Adventures in Wonderland',
     'Audiolibro integrale del romanzo fantastico di Lewis Carroll, letto da Vin Cramer.',
     'AUDIOBOOK', 2, 'Macmillan', DATE '1865-11-26', 6.90, 2.00,
     'covers/alice-in-wonderland.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-03 09:00:00+02', 6, NULL, 216, NULL,
     'https://archive.org/download/aliceinwonderland_2106_librivox/AliceWonderland8_librivox.m4b'),

    (4, '9788804666159', 'Dune',
     'Romanzo di fantascienza ambientato sul pianeta desertico Arrakis.',
     'PHYSICAL', 2, 'Ace Books', DATE '1965-08-01', 24.90, 4.00,
     'covers/dune.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-04 09:00:00+02', 2, 688, NULL, 0, NULL),

    (5, '9788809000025', 'Alice''s Adventures in Wonderland',
     'Romanzo fantastico per ragazzi: Alice segue un coniglio bianco e raggiunge un mondo surreale.',
     'EBOOK', 2, 'Macmillan', DATE '1865-11-26', 4.90, 1.50,
     'covers/alice-in-wonderland.jpg', 'DRAFT', NULL,
     TIMESTAMPTZ '2026-11-02 10:00:00+01', 6, 192, NULL, NULL,
     'https://www.gutenberg.org/ebooks/11.epub3.images'),

    (6, '9788809000032', 'The Time Machine',
     'Audiolibro integrale del romanzo di fantascienza di H. G. Wells, pubblicato nel 1895.',
     'AUDIOBOOK', 2, 'William Heinemann', DATE '1895-01-01', 6.90, 2.00,
     'covers/the-time-machine.jpg', 'PENDING', NULL,
     TIMESTAMPTZ '2026-11-20 10:00:00+01', 2, NULL, 249, NULL,
     'https://archive.org/download/time_machine_0805_librivox/The_Time_Machine_A_32kb_librivox.m4b'),

    (7, '9788890000007', 'Il viaggio incompiuto',
     'Libro respinto per incompletezza dei dati editoriali.',
     'PHYSICAL', 1, 'Edizioni Demo', DATE '2026-09-10', 17.50, 3.10,
     NULL, 'REJECTED',
     'La descrizione e i dati bibliografici devono essere completati prima di un nuovo invio.',
     TIMESTAMPTZ '2026-10-01 10:00:00+02', 7, 240, NULL, 8, NULL),

    (8, '9788809000049', 'Frankenstein',
     'Romanzo gotico in edizione digitale, ritirato dal catalogo.',
     'EBOOK', 2, 'Penguin Classics', DATE '1818-01-01', 7.90, 2.00,
     'covers/frankenstein.jpg', 'WITHDRAWN', NULL,
     TIMESTAMPTZ '2026-06-05 09:00:00+02', 1, 280, NULL, NULL,
     'https://www.gutenberg.org/cache/epub/84/pg84-images.epub'),

    (9, '9788800000009', 'Assassinio sull’Orient Express',
     'Romanzo giallo con un’indagine ambientata su un treno.',
     'PHYSICAL', 1, 'Mondadori', DATE '1934-01-01', 16.90, 3.40,
     'covers/assassinio-orient-express.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-06 09:00:00+02', 3, 256, NULL, 4, NULL),

    (10, '9788809000056', 'The Adventures of Sherlock Holmes',
     'Raccolta dei dodici racconti che introducono Sherlock Holmes e il dottor Watson.',
     'EBOOK', 2, 'George Newnes', DATE '1892-10-14', 5.90, 1.80,
     'covers/sherlock-holmes.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-07 09:00:00+02', 3, 307, NULL, NULL,
     'https://www.gutenberg.org/ebooks/1661.epub3.images'),

    (11, '9788809000063', 'Frankenstein; or, The Modern Prometheus',
     'Audiolibro integrale del romanzo gotico di Mary Shelley, pubblicato nel 1818.',
     'AUDIOBOOK', 2, 'Lackington, Hughes, Harding, Mavor & Jones', DATE '1818-01-01', 7.90, 2.00,
     'covers/frankenstein.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-08 09:00:00+02', 1, NULL, 601, NULL,
     'https://archive.org/download/frankenstein_4_2010_librivox/Frankenstein_librivox.m4b'),

    (12, '9788400000012', 'La casa degli spiriti',
     'Romanzo familiare ambientato in un paese sudamericano immaginario.',
     'PHYSICAL', 4, 'Plaza & Janés', DATE '1982-01-01', 21.90, 3.80,
     'covers/la-casa-degli-spiriti.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-06-09 09:00:00+02', 1, 480, NULL, 3, NULL),

    (13, '9788809000070', 'Pride and Prejudice',
     'Romanzo di Jane Austen pubblicato nel 1813, incentrato su Elizabeth Bennet e Fitzwilliam Darcy.',
     'EBOOK', 2, 'T. Egerton', DATE '1813-01-28', 4.90, 1.50,
     'covers/pride-and-prejudice.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-12-11 10:00:00+01', 1, 432, NULL, NULL,
     'https://www.gutenberg.org/ebooks/1342.epub3.images'),

    (14, '9788809000087', 'Dracula',
     'Romanzo gotico epistolare di Bram Stoker, pubblicato nel 1897.',
     'EBOOK', 2, 'Archibald Constable and Company', DATE '1897-05-26', 5.90, 1.80,
     'covers/dracula.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-12-11 10:05:00+01', 1, 418, NULL, NULL,
     'https://www.gutenberg.org/ebooks/345.epub3.images'),

    (15, '9788809000094', 'The Time Machine',
     'Romanzo breve di fantascienza di H. G. Wells, pubblicato nel 1895.',
     'EBOOK', 2, 'William Heinemann', DATE '1895-01-01', 3.90, 1.20,
     'covers/the-time-machine.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-12-11 10:10:00+01', 2, 84, NULL, NULL,
     'https://www.gutenberg.org/ebooks/35.epub3.images'),

    (17, '9788809000117', 'The Adventures of Sherlock Holmes',
     'Audiolibro integrale dei dodici racconti di Sherlock Holmes letti da volontari LibriVox.',
     'AUDIOBOOK', 2, 'George Newnes', DATE '1892-10-14', 7.90, 2.00,
     'covers/sherlock-holmes.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-12-11 10:20:00+01', 3, NULL, 618, NULL,
     'https://archive.org/download/adventures_holmes/Adventures%20of%20Sherlock%20Holmes_librivox.m4b'),

    (18, '9788809000124', 'Pride and Prejudice',
     'Audiolibro integrale del romanzo di Jane Austen, letto da Karen Savage.',
     'AUDIOBOOK', 2, 'T. Egerton', DATE '1813-01-28', 7.90, 2.00,
     'covers/pride-and-prejudice.jpg', 'APPROVED', NULL,
     TIMESTAMPTZ '2026-12-11 10:25:00+01', 1, NULL, 623, NULL,
     'https://archive.org/download/pride_prejudice_krs_librivox/PrideAndPrejudice_librivox.m4b')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 7. TABELLE PONTE LIBRO-AUTORE E LIBRO-GENERE
-- ---------------------------------------------------------------------------
INSERT INTO book_authors (book_id, author_id) VALUES
    (1, 3),
    (2, 4),
    (3, 11),
    (4, 9),
    (5, 11),
    (6, 13),
    (7, 1),
    (8, 7),
    (9, 8),
    (10, 12),
    (11, 7),
    (12, 10),
    (13, 14),
    (14, 15),
    (15, 13),
    (17, 12),
    (18, 14)
ON CONFLICT DO NOTHING;

INSERT INTO book_genres (book_id, genre_id) VALUES
    (1, 1), (1, 2), (1, 11),
    (2, 3), (2, 5),
    (3, 5), (3, 9),
    (4, 4), (4, 9),
    (5, 5), (5, 9),
    (6, 4), (6, 9),
    (7, 11),
    (8, 5), (8, 12),
    (9, 1), (9, 2),
    (10, 2), (10, 5),
    (11, 5), (11, 12),
    (12, 1), (12, 6),
    (13, 1), (13, 5),
    (14, 5), (14, 12),
    (15, 4), (15, 9),
    (17, 2), (17, 5),
    (18, 1), (18, 5)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 8. ORDINI
-- ---------------------------------------------------------------------------
-- SHIPPING: tutti i campi shipping_* sono valorizzati.
-- STORE_PICKUP: nessun campo shipping_*.
-- Ordini composti solo da noleggi/acquisti digitali: delivery_method NULL.
INSERT INTO orders (
    id, user_id, created_at, total_amount, card_last4, delivery_method,
    shipping_street, shipping_city, shipping_zip_code, shipping_province,
    status, shipped_at, delivered_at, picked_up_at
) OVERRIDING SYSTEM VALUE VALUES
    (1, 2, TIMESTAMPTZ '2026-10-01 10:00:00+02', 37.80, '4242', 'SHIPPING',
     'Via Po 12', 'Torino', '10124', 'TO', 'DELIVERED',
     TIMESTAMPTZ '2026-10-02 09:00:00+02',
     TIMESTAMPTZ '2026-10-04 12:00:00+02', NULL),

    (2, 3, TIMESTAMPTZ '2026-10-10 11:00:00+02', 16.90, '1111', 'STORE_PICKUP',
     NULL, NULL, NULL, NULL, 'PICKED_UP', NULL, NULL,
     TIMESTAMPTZ '2026-10-11 16:00:00+02'),

    (3, 2, TIMESTAMPTZ '2026-10-12 12:00:00+02', 8.90, '2222', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (4, 3, TIMESTAMPTZ '2026-12-01 10:00:00+01', 2.50, '3333', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (5, 2, TIMESTAMPTZ '2026-12-16 09:00:00+01', 18.90, '4242', 'SHIPPING',
     'Via Po 12', 'Torino', '10124', 'TO', 'PAID', NULL, NULL, NULL),

    (6, 3, TIMESTAMPTZ '2026-11-04 12:00:00+01', 16.90, '5555', 'STORE_PICKUP',
     NULL, NULL, NULL, NULL, 'CANCELLED', NULL, NULL, NULL),

    (7, 2, TIMESTAMPTZ '2026-12-01 13:00:00+01', 2.90, '4242', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (8, 2, TIMESTAMPTZ '2026-12-02 13:00:00+01', 4.00, '4242', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (9, 2, TIMESTAMPTZ '2026-08-01 13:00:00+02', 3.50, '4242', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (10, 2, TIMESTAMPTZ '2026-12-03 14:00:00+01', 12.90, '4242', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (11, 3, TIMESTAMPTZ '2026-11-10 12:00:00+01', 3.80, '3333', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (12, 2, TIMESTAMPTZ '2026-12-15 10:00:00+01', 24.40, '4242', 'SHIPPING',
     'Via Po 12', 'Torino', '10124', 'TO', 'SHIPPED',
     TIMESTAMPTZ '2026-12-16 09:00:00+01', NULL, NULL),

    (13, 3, TIMESTAMPTZ '2026-09-10 10:00:00+02', 3.40, '3333', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (14, 2, TIMESTAMPTZ '2026-10-03 10:00:00+02', 3.60, '4242', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (15, 2, TIMESTAMPTZ '2026-12-12 10:00:00+01', 3.00, '4242', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (16, 2, TIMESTAMPTZ '2026-12-13 10:00:00+01', 3.00, '4242', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL),

    (17, 3, TIMESTAMPTZ '2026-11-20 10:00:00+01', 3.60, '3333', NULL,
     NULL, NULL, NULL, NULL, 'COMPLETED', NULL, NULL, NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 9. RIGHE DEGLI ORDINI
-- ---------------------------------------------------------------------------
INSERT INTO order_items (
    id, order_id, book_id, type, quantity, unit_price
) OVERRIDING SYSTEM VALUE VALUES
    (1, 1, 1, 'PURCHASE', 2, 18.90),
    (2, 2, 9, 'PURCHASE', 1, 16.90),
    (3, 3, 2, 'PURCHASE', 1, 8.90),
    (4, 4, 3, 'RENTAL', 1, 2.50),
    (5, 5, 1, 'PURCHASE', 1, 18.90),
    (6, 6, 9, 'PURCHASE', 1, 16.90),
    (7, 7, 2, 'RENTAL', 1, 2.90),
    (8, 8, 4, 'RENTAL', 1, 4.00),
    (9, 9, 11, 'RENTAL', 1, 3.50),
    (10, 10, 10, 'PURCHASE', 1, 12.90),
    (11, 11, 12, 'RENTAL', 1, 3.80),
    (12, 12, 12, 'PURCHASE', 1, 21.90),
    (13, 12, 3, 'RENTAL', 1, 2.50),
    (14, 13, 9, 'RENTAL', 1, 3.40),
    (15, 14, 1, 'RENTAL', 1, 3.60),
    (16, 15, 10, 'RENTAL', 1, 3.00),
    (17, 16, 2, 'RENTAL', 1, 3.00),
    (18, 17, 1, 'RENTAL', 1, 3.60)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 10. NOLEGGI
-- ---------------------------------------------------------------------------
-- Gli ID 2 e 9 rappresentano un noleggio attivo e il relativo rinnovo in coda:
-- rental 9 parte esattamente dalla scadenza del rental 2.
-- rental 8 è attivo ed è usato sotto come rinnovo richiesto nel carrello.
INSERT INTO rentals (
    id, order_item_id, user_id, book_id, previous_rental_id, status,
    picked_up_at, start_at, due_at, returned_at,
    penalty_amount, penalty_paid_at
) OVERRIDING SYSTEM VALUE VALUES
    -- ACTIVE digitale (audiolibro)
    (1, 4, 3, 3, NULL, 'ACTIVE', NULL,
     TIMESTAMPTZ '2026-12-01 10:00:00+01',
     TIMESTAMPTZ '2026-12-31 10:00:00+01', NULL, NULL, NULL),

    -- ACTIVE digitale (ebook), con rinnovo successivo in coda
    (2, 7, 2, 2, NULL, 'ACTIVE', NULL,
     TIMESTAMPTZ '2026-12-15 10:00:00+01',
     TIMESTAMPTZ '2027-01-14 10:00:00+01', NULL, NULL, NULL),

    -- RESERVED fisico: pagato ma non ancora ritirato
    (3, 8, 2, 4, NULL, 'RESERVED', NULL, NULL, NULL, NULL, NULL, NULL),

    -- EXPIRED digitale
    (4, 9, 2, 11, NULL, 'EXPIRED', NULL,
     TIMESTAMPTZ '2026-08-01 13:00:00+02',
     TIMESTAMPTZ '2026-08-31 13:00:00+02', NULL, NULL, NULL),

    -- OVERDUE fisico: non ancora restituito
    (5, 11, 3, 12, NULL, 'OVERDUE',
     TIMESTAMPTZ '2026-11-10 12:00:00+01',
     TIMESTAMPTZ '2026-11-10 12:00:00+01',
     TIMESTAMPTZ '2026-12-10 12:00:00+01', NULL, NULL, NULL),

    -- RETURNED fisico, restituito in ritardo con penale pagata
    (6, 14, 3, 9, NULL, 'RETURNED',
     TIMESTAMPTZ '2026-09-10 10:00:00+02',
     TIMESTAMPTZ '2026-09-10 10:00:00+02',
     TIMESTAMPTZ '2026-09-20 10:00:00+02',
     TIMESTAMPTZ '2026-10-03 10:00:00+02', 6.50,
     TIMESTAMPTZ '2026-10-03 10:05:00+02'),

    -- TERMINATED fisico
    (7, 15, 2, 1, NULL, 'TERMINATED',
     TIMESTAMPTZ '2026-10-03 10:00:00+02',
     TIMESTAMPTZ '2026-10-03 10:00:00+02',
     TIMESTAMPTZ '2026-11-02 10:00:00+01', NULL, NULL, NULL),

    -- ACTIVE digitale: il carrello contiene la richiesta di rinnovo
    (8, 16, 2, 10, NULL, 'ACTIVE', NULL,
     TIMESTAMPTZ '2026-12-12 10:00:00+01',
     TIMESTAMPTZ '2027-01-11 10:00:00+01', NULL, NULL, NULL),

    -- ACTIVE digitale generato dalla riga RENTAL dell'ordine misto n. 12
    (9, 13, 2, 3, NULL, 'ACTIVE', NULL,
     TIMESTAMPTZ '2026-12-15 10:00:00+01',
     TIMESTAMPTZ '2027-01-14 10:00:00+01', NULL, NULL, NULL),

    -- SCHEDULED digitale: stesso utente/libro del noleggio precedente (id 2)
    (10, 17, 2, 2, 2, 'SCHEDULED', NULL,
     TIMESTAMPTZ '2027-01-14 10:00:00+01',
     TIMESTAMPTZ '2027-02-13 10:00:00+01', NULL, NULL, NULL),

    -- CANCELLED fisico: prenotazione annullata prima del ritiro
    (11, 18, 3, 1, NULL, 'CANCELLED', NULL, NULL, NULL, NULL, NULL, NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 11. CARRELLI (RIGHE CARRELLO)
-- ---------------------------------------------------------------------------
-- Non si inseriscono libri in bozza/rifiutati/ritirati o fisici senza copie.
-- La riga 2 è un rinnovo del noleggio attivo id=8.
INSERT INTO cart_items (
    id, user_id, book_id, type, quantity, renewal_of_rental_id, created_at
) OVERRIDING SYSTEM VALUE VALUES
    (1, 2, 1, 'PURCHASE', 1, NULL,
     TIMESTAMPTZ '2026-12-17 09:00:00+01'),
    (2, 2, 10, 'RENTAL', 1, 8,
     TIMESTAMPTZ '2026-12-17 09:05:00+01'),
    (3, 3, 9, 'PURCHASE', 1, NULL,
     TIMESTAMPTZ '2026-12-17 09:10:00+01'),
    (4, 4, 2, 'RENTAL', 1, NULL,
     TIMESTAMPTZ '2026-12-17 09:15:00+01'),
    (5, 4, 12, 'PURCHASE', 2, NULL,
     TIMESTAMPTZ '2026-12-17 09:20:00+01')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 12. RECENSIONI
-- ---------------------------------------------------------------------------
-- Ogni recensore ha acquistato o noleggiato il libro indicato.
-- Nessun autore recensisce un proprio libro.
INSERT INTO reviews (
    id, user_id, book_id, rating, text, created_at, updated_at
) OVERRIDING SYSTEM VALUE VALUES
    (1, 2, 1, 5,
     'Un romanzo coinvolgente, ricco di riferimenti storici e culturali.',
     TIMESTAMPTZ '2026-10-10 12:00:00+02', NULL),
    (2, 3, 9, 4,
     'Un giallo ben costruito. La soluzione è sorprendente.',
     TIMESTAMPTZ '2026-10-15 15:30:00+02',
     TIMESTAMPTZ '2026-10-16 09:00:00+02'),
    (3, 3, 3, 5,
     'La narrazione audio è piacevole e il racconto resta memorabile.',
     TIMESTAMPTZ '2026-12-05 17:00:00+01', NULL),
    (4, 2, 2, 3,
     'Un classico importante, anche se impegnativo da leggere.',
     TIMESTAMPTZ '2026-12-16 20:00:00+01', NULL),
    (5, 3, 12, 2,
     'La storia è interessante, ma in alcuni punti procede lentamente.',
     TIMESTAMPTZ '2026-12-01 18:00:00+01', NULL),
    (6, 2, 12, 1,
     'Non ho trovato la struttura narrativa coinvolgente.',
     TIMESTAMPTZ '2026-12-17 10:00:00+01', NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- 13. MESSAGGI DELLE CONVERSAZIONI
-- Non vengono inserite risposte autore: gli autori dei classici non hanno
-- account nel seed e non sarebbe corretto attribuire i messaggi a Elena/Luca.

-- ---------------------------------------------------------------------------
-- 14. SINCRONIZZAZIONE DELLE SEQUENZE IDENTITY
-- ---------------------------------------------------------------------------
-- Necessaria perché gli ID sono stati specificati esplicitamente nel seed.
PERFORM setval(pg_get_serial_sequence('languages', 'id'),
              COALESCE((SELECT MAX(id) FROM languages), 1),
              EXISTS (SELECT 1 FROM languages));
PERFORM setval(pg_get_serial_sequence('users', 'id'),
              COALESCE((SELECT MAX(id) FROM users), 1),
              EXISTS (SELECT 1 FROM users));
PERFORM setval(pg_get_serial_sequence('authors', 'id'),
              COALESCE((SELECT MAX(id) FROM authors), 1),
              EXISTS (SELECT 1 FROM authors));
PERFORM setval(pg_get_serial_sequence('author_requests', 'id'),
              COALESCE((SELECT MAX(id) FROM author_requests), 1),
              EXISTS (SELECT 1 FROM author_requests));
PERFORM setval(pg_get_serial_sequence('categories', 'id'),
              COALESCE((SELECT MAX(id) FROM categories), 1),
              EXISTS (SELECT 1 FROM categories));
PERFORM setval(pg_get_serial_sequence('genres', 'id'),
              COALESCE((SELECT MAX(id) FROM genres), 1),
              EXISTS (SELECT 1 FROM genres));
PERFORM setval(pg_get_serial_sequence('books', 'id'),
              COALESCE((SELECT MAX(id) FROM books), 1),
              EXISTS (SELECT 1 FROM books));
PERFORM setval(pg_get_serial_sequence('cart_items', 'id'),
              COALESCE((SELECT MAX(id) FROM cart_items), 1),
              EXISTS (SELECT 1 FROM cart_items));
PERFORM setval(pg_get_serial_sequence('orders', 'id'),
              COALESCE((SELECT MAX(id) FROM orders), 1),
              EXISTS (SELECT 1 FROM orders));
PERFORM setval(pg_get_serial_sequence('order_items', 'id'),
              COALESCE((SELECT MAX(id) FROM order_items), 1),
              EXISTS (SELECT 1 FROM order_items));
PERFORM setval(pg_get_serial_sequence('rentals', 'id'),
              COALESCE((SELECT MAX(id) FROM rentals), 1),
              EXISTS (SELECT 1 FROM rentals));
PERFORM setval(pg_get_serial_sequence('reviews', 'id'),
              COALESCE((SELECT MAX(id) FROM reviews), 1),
              EXISTS (SELECT 1 FROM reviews));
PERFORM setval(pg_get_serial_sequence('review_messages', 'id'),
              COALESCE((SELECT MAX(id) FROM review_messages), 1),
              EXISTS (SELECT 1 FROM review_messages));

END
$$;


