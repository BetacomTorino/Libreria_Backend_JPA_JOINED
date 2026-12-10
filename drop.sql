
    set client_min_messages = WARNING;

    alter table if exists author_requests 
       drop constraint if exists FK8xfup0eqco2pfwcoeie2cbirf;

    alter table if exists author_requests 
       drop constraint if exists FK793x1i61n9bmnb7ajnayva0kf;

    alter table if exists autori 
       drop constraint if exists FKl3qr66ic4tpk6pddqartu7ogp;

    alter table if exists review_messages 
       drop constraint if exists FKk8eqwasb75mni6pg60kjj84t8;

    alter table if exists review_messages 
       drop constraint if exists FKjtrk1rv0b8ekgpdv9c5bu9c46;

    alter table if exists reviews 
       drop constraint if exists FK6a9k6xvev80se5rreqvuqr7f9;

    alter table if exists reviews 
       drop constraint if exists FK6lg64xjhh6sjralxeuxxmhj31;

    drop table if exists author_requests cascade;

    drop table if exists autori cascade;

    drop table if exists books cascade;

    drop table if exists categories cascade;

    drop table if exists genres cascade;

    drop table if exists review_messages cascade;

    drop table if exists reviews cascade;

    drop table if exists utenti cascade;
