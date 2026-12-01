-- Seed starter categories and return policy defaults
-- Food defaults to not returnable as required by the project brief.

INSERT INTO categories (name, slug, description, active) VALUES
    ('Pickles & Homemade Food', 'pickles-homemade-food', 'Traditional homemade pickles, spice blends, papads, and artisanal pantry items.', TRUE),
    ('Baskets & Bamboo Craft', 'baskets-bamboo-craft', 'Handwoven bamboo, cane, and palm-leaf baskets and home accents.', TRUE),
    ('Pottery & Ceramics', 'pottery-ceramics', 'Hand-thrown clay pots, terracotta ware, and glazed ceramic vases.', TRUE),
    ('Handmade Books & Paper', 'handmade-books-paper', 'Hand-bound journals, cotton-rag paper, and illustrated indie books.', TRUE),
    ('Handloom & Textiles', 'handloom-textiles', 'Natural-dyed fabrics, handwoven stoles, and embroidered home linens.', TRUE);

INSERT INTO return_policy_defaults (category_id, default_returnable, default_days, max_days)
SELECT id, FALSE, 0, 0 FROM categories WHERE slug = 'pickles-homemade-food';

INSERT INTO return_policy_defaults (category_id, default_returnable, default_days, max_days)
SELECT id, TRUE, 7, 14 FROM categories WHERE slug IN ('baskets-bamboo-craft', 'pottery-ceramics', 'handmade-books-paper', 'handloom-textiles');
