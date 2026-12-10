
    set client_min_messages = WARNING;

    alter table if exists author_requests 
       drop constraint if exists FKpvtxl96wnv10shw2ai3r111px;

    alter table if exists author_requests 
       drop constraint if exists FK28kcelj02wcg39a4xjxg3x53d;

    alter table if exists authors 
       drop constraint if exists FK6g6ireq6qd4nxohq9ldidxfin;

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

    alter table if exists cart_items 
       drop constraint if exists FKhiu1jw80o45wfiw5tgok1xpkl;

    alter table if exists cart_items 
       drop constraint if exists FKss4odaiwn5brqwwj19b0axs1w;

    alter table if exists cart_items 
       drop constraint if exists FK709eickf3kc0dujx3ub9i7btf;

    alter table if exists order_items 
       drop constraint if exists FKi4ptndslo2pyfp9r1x0eulh9g;

    alter table if exists order_items 
       drop constraint if exists FKbioxgbv59vetrxe0ejfubep1w;

    alter table if exists orders 
       drop constraint if exists FK32ql8ubntj5uh44ph9659tiih;

    alter table if exists rentals 
       drop constraint if exists FK5yb1wg1o4r2setrwutwwo6oo6;

    alter table if exists rentals 
       drop constraint if exists FK5mhwmac3sb5exfcw5douk9jg5;

    alter table if exists rentals 
       drop constraint if exists FKtg28a0ap5fspahqtok9sqnsgb;

    alter table if exists rentals 
       drop constraint if exists FKtnhd1objf2mlb6ag6k726u269;

    alter table if exists review_messages 
       drop constraint if exists FKk8eqwasb75mni6pg60kjj84t8;

    alter table if exists review_messages 
       drop constraint if exists FKi1ehnx7uksi2b6u3lis7n0y3o;

    alter table if exists reviews 
       drop constraint if exists FK6a9k6xvev80se5rreqvuqr7f9;

    alter table if exists reviews 
       drop constraint if exists FKcgy7qjc1r99dp117y9en6lxye;

    drop table if exists author_requests cascade;

    drop table if exists authors cascade;

    drop table if exists book_authors cascade;

    drop table if exists book_genres cascade;

    drop table if exists books cascade;

    drop table if exists cart_items cascade;

    drop table if exists categories cascade;

    drop table if exists genres cascade;

    drop table if exists order_items cascade;

    drop table if exists orders cascade;

    drop table if exists rentals cascade;

    drop table if exists review_messages cascade;

    drop table if exists reviews cascade;

    drop table if exists users cascade;
