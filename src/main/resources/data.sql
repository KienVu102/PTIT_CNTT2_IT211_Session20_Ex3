-- Sample Data for Inventory System
-- This script inserts test data to demonstrate the Stream API statistics functionality

-- Insert Users (passwords are BCrypt hashed)
-- testuser / password123
INSERT INTO app_user (username, password, email) VALUES 
('testuser', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', 'test@example.com'),
('john_doe', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', 'john@example.com'),
('jane_smith', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', 'jane@example.com');

-- Insert Products
INSERT INTO product (name, price) VALUES 
('Laptop', 1200.00),
('Mouse', 25.00),
('Keyboard', 75.00),
('Monitor', 300.00),
('Headphones', 150.00),
('USB Cable', 10.00),
('Webcam', 80.00);

-- Insert Purchase Orders for testuser (user_id = 1)
-- Order 1: COMPLETED - Laptop + Mouse
INSERT INTO purchase_order (order_date, status, user_id) VALUES 
('2024-01-15', 'COMPLETED', 1),
('2024-02-20', 'COMPLETED', 1),
('2024-03-10', 'PENDING', 1),
('2024-04-05', 'CANCELED', 1);

-- Insert Purchase Orders for john_doe (user_id = 2)
INSERT INTO purchase_order (order_date, status, user_id) VALUES 
('2024-01-20', 'COMPLETED', 2),
('2024-02-25', 'COMPLETED', 2);

-- Insert Purchase Orders for jane_smith (user_id = 3)
INSERT INTO purchase_order (order_date, status, user_id) VALUES 
('2024-03-15', 'COMPLETED', 3);

-- Insert Order Items for testuser's orders
-- Order 1 (id=1): Laptop (qty=1, $1200) + Mouse (qty=2, $25) = $1250
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES 
(1, 1, 1, 1200.00),  -- Laptop
(1, 2, 2, 25.00);     -- Mouse

-- Order 2 (id=2): Keyboard (qty=1, $75) + Monitor (qty=1, $300) + Headphones (qty=1, $150) = $525
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES 
(2, 3, 1, 75.00),     -- Keyboard
(2, 4, 1, 300.00),    -- Monitor
(2, 5, 1, 150.00);    -- Headphones

-- Order 3 (id=3): PENDING order - USB Cable (qty=5, $10)
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES 
(3, 6, 5, 10.00);     -- USB Cable

-- Order 4 (id=4): CANCELED order - Webcam (qty=1, $80)
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES 
(4, 7, 1, 80.00);     -- Webcam

-- Insert Order Items for john_doe's orders
-- Order 5 (id=5): Laptop (qty=1, $1200) + Keyboard (qty=1, $75) = $1275
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES 
(5, 1, 1, 1200.00),   -- Laptop
(5, 3, 1, 75.00);     -- Keyboard

-- Order 6 (id=6): Monitor (qty=2, $300) = $600
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES 
(6, 4, 2, 300.00);    -- Monitor

-- Insert Order Items for jane_smith's orders
-- Order 7 (id=7): Mouse (qty=3, $25) + Headphones (qty=1, $150) = $225
INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES 
(7, 2, 3, 25.00),     -- Mouse
(7, 5, 1, 150.00);    -- Headphones

-- Expected Results for testuser (user_id = 1):
-- Total Spent: $1250 (Order 1) + $525 (Order 2) = $1775.00
-- Purchased Items: Laptop, Mouse, Keyboard, Monitor, Headphones (5 unique products)
-- Note: PENDING and CANCELED orders are excluded from statistics
