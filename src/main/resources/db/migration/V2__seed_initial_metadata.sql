
-- =========================================
-- V2: Initial Seed Data
-- Indigenous Craft Platform
-- =========================================

-- 1. CATEGORIES
INSERT INTO category (name, normalized_name, created_at)
VALUES
    ('Textiles & Weaving', 'textiles & weaving', CURRENT_TIMESTAMP),
    ('Ceramics & Pottery', 'ceramics & pottery', CURRENT_TIMESTAMP),
    ('Jewelry & Beadwork', 'jewelry & beadwork', CURRENT_TIMESTAMP),
    ('Woodcraft', 'woodcraft', CURRENT_TIMESTAMP),
    ('Leather Crafts', 'leather crafts', CURRENT_TIMESTAMP),
    ('Metalwork', 'metalwork', CURRENT_TIMESTAMP),
    ('Basketry & Natural Fibers', 'basketry & natural fibers', CURRENT_TIMESTAMP),
    ('Embroidery & Needlework', 'embroidery & needlework', CURRENT_TIMESTAMP),
    ('Glasswork', 'glasswork', CURRENT_TIMESTAMP),
    ('Paper Arts & Printmaking', 'paper arts & printmaking', CURRENT_TIMESTAMP);


-- 2. COMMON ATTRIBUTE DEFINITIONS
INSERT INTO attribute_definition
    (name, type, multi_select, allow_other, is_common,
     applicable_level, is_active, sort_order, created_at)
VALUES
    ('Material', 'CHOICE', TRUE, FALSE, TRUE, 'CRAFT', TRUE, 1, CURRENT_TIMESTAMP),
    ('Color', 'COLOR', TRUE, FALSE, TRUE, 'CRAFT', TRUE, 2, CURRENT_TIMESTAMP),
    ('Technique', 'CHOICE', TRUE, FALSE, TRUE, 'CRAFT', TRUE, 3, CURRENT_TIMESTAMP),
    ('Region', 'CHOICE', TRUE, FALSE, TRUE, 'CRAFT', TRUE, 4, CURRENT_TIMESTAMP),
    ('Community / culture', 'CHOICE', TRUE, TRUE, TRUE, 'CRAFT', TRUE, 5, CURRENT_TIMESTAMP),
    ('Intended use', 'CHOICE', TRUE, FALSE, TRUE, 'CRAFT', TRUE, 6, CURRENT_TIMESTAMP),
    ('Pattern style', 'CHOICE', TRUE, FALSE, TRUE, 'CRAFT', TRUE, 7, CURRENT_TIMESTAMP),
    ('Maker', 'TEXT', FALSE, FALSE, TRUE, 'CRAFT', TRUE, 8, CURRENT_TIMESTAMP),
    ('Period', 'TEXT', FALSE, FALSE, TRUE, 'CRAFT', TRUE, 9, CURRENT_TIMESTAMP),
    ('Width', 'NUMBER', FALSE, FALSE, TRUE, 'CRAFT', TRUE, 10, CURRENT_TIMESTAMP),
    ('Length', 'NUMBER', FALSE, FALSE, TRUE, 'CRAFT', TRUE, 11, CURRENT_TIMESTAMP),
    ('Height', 'NUMBER', FALSE, FALSE, TRUE, 'CRAFT', TRUE, 12, CURRENT_TIMESTAMP),
    ('Weight', 'NUMBER', FALSE, FALSE, TRUE, 'CRAFT', TRUE, 13, CURRENT_TIMESTAMP);


-- 3. CATEGORY-SPECIFIC ATTRIBUTE DEFINITIONS
INSERT INTO attribute_definition
    (name, type, multi_select, allow_other, is_common,
     applicable_level, is_active, sort_order, created_at)
VALUES
    ('Textile form', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 101, CURRENT_TIMESTAMP),
    ('Weave structure', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 102, CURRENT_TIMESTAMP),

    ('Ceramic form', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 103, CURRENT_TIMESTAMP),
    ('Glaze', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 104, CURRENT_TIMESTAMP),

    ('Jewelry type', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 105, CURRENT_TIMESTAMP),
    ('Gemstone', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 106, CURRENT_TIMESTAMP),

    ('Wood type', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 107, CURRENT_TIMESTAMP),
    ('Finish', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 108, CURRENT_TIMESTAMP),

    ('Leather type', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 109, CURRENT_TIMESTAMP),
    ('Tanning method', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 110, CURRENT_TIMESTAMP),

    ('Metalwork form', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 111, CURRENT_TIMESTAMP),
    ('Surface decoration', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 112, CURRENT_TIMESTAMP),

    ('Basketry method', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 113, CURRENT_TIMESTAMP),
    ('Basketry form', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 114, CURRENT_TIMESTAMP),

    ('Stitch type', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 115, CURRENT_TIMESTAMP),
    ('Needlework form', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 116, CURRENT_TIMESTAMP),

    ('Glass technique', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 117, CURRENT_TIMESTAMP),
    ('Glass form', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 118, CURRENT_TIMESTAMP),

    ('Print method', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 119, CURRENT_TIMESTAMP),
    ('Paper form', 'CHOICE', FALSE, FALSE, FALSE, 'CRAFT', TRUE, 120, CURRENT_TIMESTAMP);


-- 4. CATEGORY-ATTRIBUTE RELATIONSHIPS
INSERT INTO category_attribute (category_id, attribute_id)
SELECT c.id, a.id
FROM (
    VALUES
        ('Textiles & Weaving', 'Textile form'),
        ('Textiles & Weaving', 'Weave structure'),

        ('Ceramics & Pottery', 'Ceramic form'),
        ('Ceramics & Pottery', 'Glaze'),

        ('Jewelry & Beadwork', 'Jewelry type'),
        ('Jewelry & Beadwork', 'Gemstone'),

        ('Woodcraft', 'Wood type'),
        ('Woodcraft', 'Finish'),

        ('Leather Crafts', 'Leather type'),
        ('Leather Crafts', 'Tanning method'),

        ('Metalwork', 'Metalwork form'),
        ('Metalwork', 'Surface decoration'),

        ('Basketry & Natural Fibers', 'Basketry method'),
        ('Basketry & Natural Fibers', 'Basketry form'),

        ('Embroidery & Needlework', 'Stitch type'),
        ('Embroidery & Needlework', 'Needlework form'),

        ('Glasswork', 'Glass technique'),
        ('Glasswork', 'Glass form'),

        ('Paper Arts & Printmaking', 'Print method'),
        ('Paper Arts & Printmaking', 'Paper form')
) AS mapping(category_name, attribute_name)
JOIN category c ON c.name = mapping.category_name
JOIN attribute_definition a ON a.name = mapping.attribute_name;


-- 5. COMMON ATTRIBUTE OPTIONS
INSERT INTO attribute_option
    (attribute_id, value, created_at)
SELECT a.id, v.option_value, CURRENT_TIMESTAMP
FROM (
    VALUES
        ('Material', 'Wool'),
        ('Material', 'Cotton'),
        ('Material', 'Silk'),
        ('Material', 'Linen'),
        ('Material', 'Hemp'),
        ('Material', 'Clay'),
        ('Material', 'Porcelain'),
        ('Material', 'Wood'),
        ('Material', 'Leather'),
        ('Material', 'Copper'),
        ('Material', 'Brass'),
        ('Material', 'Silver'),
        ('Material', 'Gold'),
        ('Material', 'Iron'),
        ('Material', 'Bronze'),
        ('Material', 'Glass'),
        ('Material', 'Paper'),
        ('Material', 'Stone'),
        ('Material', 'Bone and horn'),
        ('Material', 'Reed, straw and grass'),

        ('Technique', 'Hand-woven'),
        ('Technique', 'Hand-knotted'),
        ('Technique', 'Flatweave'),
        ('Technique', 'Hand-painted'),
        ('Technique', 'Hand-carved'),
        ('Technique', 'Hand-thrown'),
        ('Technique', 'Hand-built'),
        ('Technique', 'Hand-hammered'),
        ('Technique', 'Casting'),
        ('Technique', 'Forging'),
        ('Technique', 'Blowing'),
        ('Technique', 'Embroidery'),
        ('Technique', 'Coiling and plaiting'),
        ('Technique', 'Tooling'),
        ('Technique', 'Block printing'),
        ('Technique', 'Natural dyeing'),

        ('Region', 'Anatolia'),
        ('Region', 'Southeastern Anatolia'),
        ('Region', 'Aegean'),
        ('Region', 'Caucasus'),
        ('Region', 'Balkans'),
        ('Region', 'Middle Atlas'),
        ('Region', 'Sahara'),
        ('Region', 'West Africa'),
        ('Region', 'East Africa'),
        ('Region', 'Southern Africa'),
        ('Region', 'Persian Plateau'),
        ('Region', 'Central Asia'),
        ('Region', 'Rajasthan'),
        ('Region', 'Himalayas'),
        ('Region', 'Southeast Asia'),
        ('Region', 'East Asia'),
        ('Region', 'Pacific Islands'),
        ('Region', 'Andes'),
        ('Region', 'Puebla'),
        ('Region', 'Oaxaca'),
        ('Region', 'Arctic'),
        ('Region', 'Northern Europe'),

        ('Community / culture', 'Amazigh (Berber)'),
        ('Community / culture', 'Yörük'),
        ('Community / culture', 'Turkmen'),
        ('Community / culture', 'Bedouin'),
        ('Community / culture', 'Tuareg'),
        ('Community / culture', 'Maasai'),
        ('Community / culture', 'Ashanti'),
        ('Community / culture', 'Navajo (Diné)'),
        ('Community / culture', 'Zapotec'),
        ('Community / culture', 'Maya'),
        ('Community / culture', 'Inuit'),
        ('Community / culture', 'Kazakh'),
        ('Community / culture', 'Hmong'),
        ('Community / culture', 'Māori'),
        ('Community / culture', 'Sámi'),

        ('Intended use', 'Decoration'),
        ('Intended use', 'Daily use'),
        ('Intended use', 'Cooking and serving'),
        ('Intended use', 'Clothing and accessories'),
        ('Intended use', 'Ceremonial or ritual'),
        ('Intended use', 'Storage and carrying'),
        ('Intended use', 'Toys and play'),
        ('Intended use', 'Tools'),

        ('Pattern style', 'Geometric'),
        ('Pattern style', 'Floral'),
        ('Pattern style', 'Figurative'),
        ('Pattern style', 'Calligraphic'),
        ('Pattern style', 'Striped'),
        ('Pattern style', 'Abstract')
) AS v(attribute_name, option_value)
JOIN attribute_definition a ON a.name = v.attribute_name;


-- 6. COLOR OPTIONS
INSERT INTO attribute_option
    (attribute_id, value, color_hex, created_at)
SELECT a.id, v.color_name, v.color_hex, CURRENT_TIMESTAMP
FROM (
    VALUES
        ('Red', '#B5452E'),
        ('Orange', '#D9772B'),
        ('Yellow', '#E0B040'),
        ('Green', '#4C7A4A'),
        ('Turquoise', '#2A8C8A'),
        ('Blue', '#2F5D9E'),
        ('Indigo', '#1F3A6B'),
        ('Purple', '#6B3F7A'),
        ('Pink', '#D98BA0'),
        ('Brown', '#8A5A3C'),
        ('Black', '#2B2B2B'),
        ('White', '#F4F1EA'),
        ('Gray', '#8D8D8D'),
        ('Gold', '#C9A24A'),
        ('Silver', '#B8B8B8'),
        ('Copper', '#B87333')
) AS v(color_name, color_hex)
JOIN attribute_definition a ON a.name = 'Color';


-- 7. CATEGORY-SPECIFIC ATTRIBUTE OPTIONS
INSERT INTO attribute_option (attribute_id, value, created_at)
SELECT a.id, v.option_value, CURRENT_TIMESTAMP
FROM (
    VALUES
        ('Textile form', 'Rug'),
        ('Textile form', 'Kilim'),
        ('Textile form', 'Blanket'),
        ('Textile form', 'Fabric'),
        ('Textile form', 'Garment'),
        ('Textile form', 'Wall hanging'),
        ('Weave structure', 'Flatweave'),
        ('Weave structure', 'Pile (knotted)'),
        ('Weave structure', 'Brocade'),
        ('Weave structure', 'Twill'),
        ('Weave structure', 'Plain weave'),

        ('Ceramic form', 'Plate'),
        ('Ceramic form', 'Bowl'),
        ('Ceramic form', 'Vase'),
        ('Ceramic form', 'Jug'),
        ('Ceramic form', 'Tile'),
        ('Ceramic form', 'Figure'),
        ('Glaze', 'Unglazed'),
        ('Glaze', 'Glazed'),
        ('Glaze', 'Lustre'),
        ('Glaze', 'Slip-painted'),

        ('Jewelry type', 'Necklace'),
        ('Jewelry type', 'Bracelet'),
        ('Jewelry type', 'Ring'),
        ('Jewelry type', 'Earrings'),
        ('Jewelry type', 'Brooch'),
        ('Jewelry type', 'Headpiece'),
        ('Gemstone', 'Turquoise'),
        ('Gemstone', 'Coral'),
        ('Gemstone', 'Amber'),
        ('Gemstone', 'Garnet'),
        ('Gemstone', 'Lapis lazuli'),
        ('Gemstone', 'Agate'),
        ('Gemstone', 'Pearl'),
        ('Gemstone', 'Glass bead'),

        ('Wood type', 'Walnut'),
        ('Wood type', 'Oak'),
        ('Wood type', 'Olive'),
        ('Wood type', 'Cedar'),
        ('Wood type', 'Teak'),
        ('Wood type', 'Beech'),
        ('Wood type', 'Pine'),
        ('Wood type', 'Ebony'),
        ('Finish', 'Oiled'),
        ('Finish', 'Waxed'),
        ('Finish', 'Lacquered'),
        ('Finish', 'Painted'),
        ('Finish', 'Unfinished'),

        ('Leather type', 'Cow'),
        ('Leather type', 'Goat'),
        ('Leather type', 'Sheep'),
        ('Leather type', 'Camel'),
        ('Leather type', 'Buffalo'),
        ('Tanning method', 'Vegetable'),
        ('Tanning method', 'Chrome'),
        ('Tanning method', 'Smoke'),

        ('Metalwork form', 'Cookware'),
        ('Metalwork form', 'Serving ware'),
        ('Metalwork form', 'Lamp or lantern'),
        ('Metalwork form', 'Container'),
        ('Metalwork form', 'Tool'),
        ('Metalwork form', 'Ornament'),
        ('Surface decoration', 'Engraved'),
        ('Surface decoration', 'Chased'),
        ('Surface decoration', 'Inlaid'),
        ('Surface decoration', 'Etched'),
        ('Surface decoration', 'Patinated'),
        ('Surface decoration', 'Plain'),

        ('Basketry method', 'Coiled'),
        ('Basketry method', 'Twined'),
        ('Basketry method', 'Plaited'),
        ('Basketry method', 'Wickerwork'),
        ('Basketry form', 'Basket'),
        ('Basketry form', 'Mat'),
        ('Basketry form', 'Hat'),
        ('Basketry form', 'Bag'),
        ('Basketry form', 'Container'),
        ('Basketry form', 'Fish trap'),

        ('Stitch type', 'Satin stitch'),
        ('Stitch type', 'Chain stitch'),
        ('Stitch type', 'Cross-stitch'),
        ('Stitch type', 'Couching'),
        ('Stitch type', 'Applique'),
        ('Stitch type', 'Quilting'),
        ('Needlework form', 'Panel'),
        ('Needlework form', 'Garment'),
        ('Needlework form', 'Household linen'),
        ('Needlework form', 'Accessory'),

        ('Glass technique', 'Blown'),
        ('Glass technique', 'Lampwork'),
        ('Glass technique', 'Fused'),
        ('Glass technique', 'Stained'),
        ('Glass technique', 'Cast'),
        ('Glass technique', 'Cut or engraved'),
        ('Glass form', 'Vessel'),
        ('Glass form', 'Bead'),
        ('Glass form', 'Panel'),
        ('Glass form', 'Ornament'),
        ('Glass form', 'Lamp'),

        ('Print method', 'Woodblock'),
        ('Print method', 'Linocut'),
        ('Print method', 'Screen print'),
        ('Print method', 'Letterpress'),
        ('Print method', 'Etching'),
        ('Print method', 'Marbling'),
        ('Paper form', 'Print'),
        ('Paper form', 'Book'),
        ('Paper form', 'Scroll'),
        ('Paper form', 'Cut paper')
) AS v(attribute_name, option_value)
JOIN attribute_definition a ON a.name = v.attribute_name;


-- 8. UNITS
INSERT INTO unit (name, symbol, unit_group, is_active)
VALUES
    ('Millimeter', 'mm', 'LENGTH', TRUE),
    ('Centimeter', 'cm', 'LENGTH', TRUE),
    ('Meter', 'm', 'LENGTH', TRUE),
    ('Inch', 'in', 'LENGTH', TRUE),
    ('Foot', 'ft', 'LENGTH', TRUE),

    ('Milligram', 'mg', 'WEIGHT', TRUE),
    ('Gram', 'g', 'WEIGHT', TRUE),
    ('Kilogram', 'kg', 'WEIGHT', TRUE),
    ('Ounce', 'oz', 'WEIGHT', TRUE),
    ('Pound', 'lb', 'WEIGHT', TRUE),
    ('Carat', 'carat', 'WEIGHT', TRUE);


-- 9. ATTRIBUTE-UNIT RELATIONSHIPS
INSERT INTO attribute_unit (attribute_id, unit_id)
SELECT a.id, u.id
FROM (
    VALUES
        ('Width', 'mm'),
        ('Width', 'cm'),
        ('Width', 'm'),
        ('Width', 'in'),
        ('Width', 'ft'),

        ('Length', 'mm'),
        ('Length', 'cm'),
        ('Length', 'm'),
        ('Length', 'in'),
        ('Length', 'ft'),

        ('Height', 'mm'),
        ('Height', 'cm'),
        ('Height', 'm'),
        ('Height', 'in'),
        ('Height', 'ft'),

        ('Weight', 'g'),
        ('Weight', 'kg'),
        ('Weight', 'oz'),
        ('Weight', 'lb')
) AS mapping(attribute_name, unit_symbol)
JOIN attribute_definition a ON a.name = mapping.attribute_name
JOIN unit u ON u.symbol = mapping.unit_symbol;