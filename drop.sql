
    set client_min_messages = WARNING;

    alter table if exists author_requests 
       drop constraint if exists FK8xfup0eqco2pfwcoeie2cbirf;

    alter table if exists author_requests 
       drop constraint if exists FK793x1i61n9bmnb7ajnayva0kf;

    alter table if exists autori 
       drop constraint if exists FKl3qr66ic4tpk6pddqartu7ogp;

    drop table if exists author_requests cascade;

    drop table if exists autori cascade;

    drop table if exists categories cascade;

    drop table if exists genres cascade;

    drop table if exists utenti cascade;
