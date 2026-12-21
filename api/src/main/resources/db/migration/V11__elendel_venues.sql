-- Venues named after places in Elendel. Renamed in place, so existing applications keep theirs.
update venue set name = 'Dampmere Park' where name = 'Tower Green';
update venue set name = 'Field of Rebirth' where name = 'Lakeside Park';
update venue set name = 'Demoux Promenade' where name = 'Market Street';
update venue set name = 'Lestib Square' where name = 'Civic Plaza';
