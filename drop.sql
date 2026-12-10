
    set client_min_messages = WARNING;

    alter table if exists author 
       drop constraint if exists FKqhtybqur3lfhup9k7vnyo2g82;

    alter table if exists author_requests 
       drop constraint if exists FK7c7nhc3qh1493br279l2y83e0;

    alter table if exists author_requests 
       drop constraint if exists FK28kcelj02wcg39a4xjxg3x53d;

    alter table if exists books 
       drop constraint if exists FK8el3ddb59ciucupyc17vu7835;

    alter table if exists review_messages 
       drop constraint if exists FKk8eqwasb75mni6pg60kjj84t8;

    alter table if exists review_messages 
       drop constraint if exists FKi1ehnx7uksi2b6u3lis7n0y3o;

    alter table if exists reviews 
       drop constraint if exists FK6a9k6xvev80se5rreqvuqr7f9;

    alter table if exists reviews 
       drop constraint if exists FKcgy7qjc1r99dp117y9en6lxye;

    drop table if exists author cascade;

    drop table if exists author_requests cascade;

    drop table if exists books cascade;

    drop table if exists category cascade;

    drop table if exists genres cascade;

    drop table if exists review_messages cascade;

    drop table if exists reviews cascade;

    drop table if exists users cascade;
