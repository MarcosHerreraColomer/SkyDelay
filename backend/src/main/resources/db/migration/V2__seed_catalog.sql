-- Catálogo de aeropuertos y aerolíneas. Solo el catálogo: los vuelos
-- históricos los siembra SyntheticDataSeeder en código Java para que
-- los patrones (hora, viento, congestión...) queden correlados.

INSERT INTO airports (iata, icao, name, city, country, latitude, longitude) VALUES
    ('MAD','LEMD','Adolfo Suárez Madrid-Barajas','Madrid','España',  40.4936,  -3.5668),
    ('BCN','LEBL','Josep Tarradellas Barcelona-El Prat','Barcelona','España', 41.2974,  2.0833),
    ('PMI','LEPA','Palma de Mallorca','Palma','España',           39.5517,  2.7388),
    ('AGP','LEMG','Málaga-Costa del Sol','Málaga','España',       36.6749, -4.4991),
    ('VLC','LEVC','Valencia','Valencia','España',                 39.4893, -0.4816),
    ('SVQ','LEZL','Sevilla','Sevilla','España',                   37.4180, -5.8931),
    ('BIO','LEBB','Bilbao','Bilbao','España',                     43.3011, -2.9106),
    ('ALC','LEAL','Alicante-Elche','Alicante','España',           38.2822, -0.5582),
    ('LPA','GCLP','Gran Canaria','Las Palmas','España',           27.9319,-15.3866),
    ('TFN','GCXO','Tenerife Norte','Tenerife','España',           28.4827,-16.3415);

INSERT INTO airlines (iata, icao, name) VALUES
    ('IB','IBE','Iberia'),
    ('VY','VLG','Vueling'),
    ('UX','AEA','Air Europa'),
    ('FR','RYR','Ryanair'),
    ('VB','EVE','Iberia Express'),
    ('VL','BLA','Volotea');
