
    set client_min_messages = WARNING;

    alter table if exists author_requests 
       drop constraint if exists FKpvtxl96wnv10shw2ai3r111px;

    alter table if exists author_requests 
       drop constraint if exists FK28kcelj02wcg39a4xjxg3x53d;

    alter table if exists authors 
       drop constraint if exists FK6g6ireq6qd4nxohq9ldidxfin;

<<<<<<< Updated upstream
    alter table if exists review_messages 
       drop constraint if exists FKk8eqwasb75mni6pg60kjj84t8;

    alter table if exists review_messages 
       drop constraint if exists FKi1ehnx7uksi2b6u3lis7n0y3o;

    alter table if exists reviews 
       drop constraint if exists FK6a9k6xvev80se5rreqvuqr7f9;

    alter table if exists reviews 
       drop constraint if exists FKcgy7qjc1r99dp117y9en6lxye;

    drop table if exists author cascade;
=======
    alter table if exists book_authors 
       drop constraint if exists FKo86065vktj3hy1m7syr9cn7va;

    alter table if exists book_authors 
       drop constraint if exists FKbhqtkv2cndf10uhtknaqbyo0a;

    alter table if exists book_genres 
       drop constraint if exists FK6ce5ct13whb85xqu83jmceboj;

    alter table if exists book_genres 
       drop constraint if exists FKtqnlma9c5byf3gfqsuu0ebrl5;

    alter table if exists books 
       drop constraint if exists FKleqa3hhc0uhfvurq6mil47xk0;
>>>>>>> Stashed changes

    drop table if exists author_requests cascade;

    drop table if exists authors cascade;

    drop table if exists book_authors cascade;

    drop table if exists book_genres cascade;

    drop table if exists books cascade;

    drop table if exists categories cascade;

    drop table if exists genres cascade;

    drop table if exists review_messages cascade;

    drop table if exists reviews cascade;

    drop table if exists users cascade;
