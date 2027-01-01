-- Test data for Member 4's sales tests, taken from Member 4's own database.
-- Loaded by ci/deploy-app.ps1 into the empty CI database after the app has
-- created its tables. User accounts are left out on purpose: the app creates
-- "admin" and "user" itself.
--
-- The tests rely on: plant 6 out of stock, plant 11 "orange" at 45.00 in
-- stock, at least 11 sales, sales on 2026-12-13 and a purchase by "user".

INSERT INTO categories (id, name, parent_id, created_at) VALUES
  (1, 'CatTst1', NULL, '2026-12-13 05:29:09.624315'),
  (2, 'cat', 1, '2026-12-13 05:30:55.549343'),
  (3, 'cat2', 1, '2026-12-13 05:57:32.614825');

INSERT INTO plants (id, name, category_id, price, quantity, created_at) VALUES
  (5, 'plant1', 2, 10.00, 21, '2026-12-13 05:57:54.864779'),
  (6, 'plant2', 2, 0.07, 0, '2026-12-13 05:58:18.105651'),
  (11, 'orange', 2, 45.00, 30, '2026-12-13 08:37:58.495763'),
  (12, 'carrot', 3, 10.00, 0, '2026-12-13 08:56:02.714249'),
  (13, 'test', 3, 0.10, 499, '2026-12-13 08:57:31.534906'),
  (15, 'Indoor plants', 2, 0.00, 15, '2026-12-13 09:39:58.705684');

-- Sales made by the Admin (no customer)
INSERT INTO sales (id, plant_id, customer_id, quantity, unit_price, total_price, sold_at) VALUES
  (17, 6, NULL, 1, 30.00, 30.00, '2026-12-13 06:11:23.412264'),
  (18, 6, NULL, 1, 30.00, 30.00, '2026-12-13 06:11:38.390316'),
  (20, 6, NULL, 1, 1250.00, 1250.00, '2026-12-13 06:14:51.115739'),
  (21, 6, NULL, 5, 1250.00, 6250.00, '2026-12-13 06:16:12.669693'),
  (22, 6, NULL, 10, 1250.00, 12500.00, '2026-12-13 06:16:50.595174'),
  (26, 6, NULL, 3, 19.99, 59.97, '2026-12-13 06:30:50.898015'),
  (27, 6, NULL, 100, 0.07, 7.00, '2026-12-13 06:31:17.763875'),
  (38, 12, NULL, 1, 0.00, 0.00, '2026-12-13 11:42:23.598131'),
  (39, 15, NULL, 20, 0.00, 0.00, '2026-12-13 11:43:38.877653'),
  (42, 11, NULL, 5, 45.00, 225.00, '2026-12-13 14:35:00.987486'),
  (43, 11, NULL, 10, 45.00, 450.00, '2026-12-13 14:35:38.299900'),
  (44, 11, NULL, 35, 45.00, 1575.00, '2026-12-13 14:38:59.970632'),
  (45, 13, NULL, 1, 0.10, 0.10, '2026-12-13 14:42:50.141290'),
  (46, 6, NULL, 8, 0.07, 0.56, '2026-12-13 15:00:28.697717'),
  (47, 5, NULL, 1, 10.00, 10.00, '2026-12-13 15:01:29.796578');

-- Purchases made by the default client
SET @client = (SELECT id FROM users WHERE username = 'user');
INSERT INTO sales (id, plant_id, customer_id, quantity, unit_price, total_price, sold_at) VALUES
  (40, 11, @client, 6, 45.00, 270.00, '2026-12-13 11:45:39.043782'),
  (48, 5, @client, 10, 10.00, 100.00, '2026-12-13 15:04:17.398626'),
  (49, 11, @client, 12, 45.00, 540.00, '2026-12-13 15:08:35.603826');
