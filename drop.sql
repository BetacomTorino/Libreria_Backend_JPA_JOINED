
    set client_min_messages = WARNING;

    alter table if exists author 
       drop constraint if exists FKqhtybqur3lfhup9k7vnyo2g82;

    alter table if exists author_requests 
       drop constraint if exists FK7c7nhc3qh1493br279l2y83e0;

    alter table if exists author_requests 
       drop constraint if exists FK28kcelj02wcg39a4xjxg3x53d;

    alter table if exists books 
       drop constraint if exists FK8el3ddb59ciucupyc17vu7835;

    drop table if exists author cascade;

    drop table if exists author_requests cascade;

    drop table if exists books cascade;

    drop table if exists category cascade;

    drop table if exists genres cascade;

    drop table if exists users cascade;
